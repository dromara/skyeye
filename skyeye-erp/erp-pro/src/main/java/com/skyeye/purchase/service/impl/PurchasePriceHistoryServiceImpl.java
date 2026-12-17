package com.skyeye.purchase.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skyeye.annotation.service.SkyeyeService;
import com.skyeye.base.business.service.impl.SkyeyeBusinessServiceImpl;
import com.skyeye.common.constans.CommonConstants;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.util.DateUtil;
import com.skyeye.common.util.mybatisplus.MybatisPlusUtil;
import com.skyeye.entity.ErpOrderItem;
import com.skyeye.material.service.MaterialNormsService;
import com.skyeye.material.service.MaterialService;
import com.skyeye.purchase.dao.PurchasePriceHistoryDao;
import com.skyeye.purchase.entity.PurchaseOrder;
import com.skyeye.purchase.entity.PurchasePriceHistory;
import com.skyeye.purchase.service.PurchasePriceHistoryService;
import com.skyeye.supplier.service.SupplierService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@SkyeyeService(name = "采购历史价", groupName = "采购模块")
public class PurchasePriceHistoryServiceImpl extends SkyeyeBusinessServiceImpl<PurchasePriceHistoryDao, PurchasePriceHistory>
    implements PurchasePriceHistoryService {

    @Autowired
    private SupplierService supplierService;

    @Autowired
    private MaterialService materialService;

    @Autowired
    private MaterialNormsService materialNormsService;

    @Override
    public QueryWrapper<PurchasePriceHistory> getQueryWrapper(CommonPageInfo commonPageInfo) {
        QueryWrapper<PurchasePriceHistory> wrapper = super.getQueryWrapper(commonPageInfo);
        String supplierId = StrUtil.blankToDefault(commonPageInfo.getHolderId(), commonPageInfo.getObjectId());
        if (StrUtil.isNotBlank(supplierId)) {
            wrapper.eq(MybatisPlusUtil.toColumns(PurchasePriceHistory::getSupplierId), supplierId);
        }
        String materialId = commonPageInfo.getCustomParamsMapStr("materialId");
        if (StrUtil.isNotBlank(materialId)) {
            wrapper.eq(MybatisPlusUtil.toColumns(PurchasePriceHistory::getMaterialId), materialId);
        }
        String normsId = commonPageInfo.getCustomParamsMapStr("normsId");
        if (StrUtil.isNotBlank(normsId)) {
            wrapper.eq(MybatisPlusUtil.toColumns(PurchasePriceHistory::getNormsId), normsId);
        }
        if (StrUtil.isNotBlank(commonPageInfo.getStartTime())) {
            wrapper.ge(MybatisPlusUtil.toColumns(PurchasePriceHistory::getOperTime), commonPageInfo.getStartTime());
        }
        if (StrUtil.isNotBlank(commonPageInfo.getEndTime())) {
            wrapper.le(MybatisPlusUtil.toColumns(PurchasePriceHistory::getOperTime), commonPageInfo.getEndTime());
        }
        wrapper.orderByDesc(MybatisPlusUtil.toColumns(PurchasePriceHistory::getOperTime));
        return wrapper;
    }

    @Override
    public List<Map<String, Object>> queryPageDataList(InputObject inputObject) {
        List<Map<String, Object>> beans = super.queryPageDataList(inputObject);
        supplierService.setMationForMap(beans, "supplierId", "supplierMation");
        materialService.setMationForMap(beans, "materialId", "materialMation");
        materialNormsService.setMationForMap(beans, "normsId", "normsMation");
        return beans;
    }

    @Override
    public void writeByPurchaseOrder(PurchaseOrder order) {
        if (order == null || StrUtil.isBlank(order.getId()) || StrUtil.isBlank(order.getHolderId())) {
            return;
        }
        List<ErpOrderItem> items = order.getErpOrderItemList();
        if (CollectionUtil.isEmpty(items)) {
            return;
        }
        QueryWrapper<PurchasePriceHistory> deleteWrapper = new QueryWrapper<>();
        deleteWrapper.eq(MybatisPlusUtil.toColumns(PurchasePriceHistory::getOrderId), order.getId());
        remove(deleteWrapper);

        String operTime = StrUtil.blankToDefault(order.getOperTime(), DateUtil.getTimeAndToString());
        String userId = StrUtil.blankToDefault(order.getCreateId(), CommonConstants.ADMIN_USER_ID);
        List<PurchasePriceHistory> rows = new ArrayList<>();
        for (ErpOrderItem item : items) {
            if (item == null || StrUtil.isBlank(item.getMaterialId()) || StrUtil.isBlank(item.getNormsId())) {
                continue;
            }
            PurchasePriceHistory row = new PurchasePriceHistory();
            row.setSupplierId(order.getHolderId());
            row.setMaterialId(item.getMaterialId());
            row.setNormsId(item.getNormsId());
            row.setPrice(StrUtil.blankToDefault(item.getUnitPrice(), "0"));
            row.setTaxRate(StrUtil.blankToDefault(item.getTaxRate(), "0"));
            row.setCount(StrUtil.blankToDefault(item.getOperNumber(), "0"));
            row.setOrderId(order.getId());
            row.setOrderOddNumber(order.getOddNumber());
            row.setOperTime(operTime);
            rows.add(row);
        }
        if (CollectionUtil.isNotEmpty(rows)) {
            createEntity(rows, userId);
        }
    }
}
