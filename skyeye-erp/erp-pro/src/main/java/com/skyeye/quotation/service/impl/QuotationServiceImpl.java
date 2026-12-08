package com.skyeye.quotation.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.skyeye.annotation.service.SkyeyeService;
import com.skyeye.base.business.service.impl.SkyeyeBusinessServiceImpl;
import com.skyeye.business.classenum.OrderItemQualityInspectionType;
import com.skyeye.common.constans.CommonNumConstants;
import com.skyeye.common.enumeration.CorrespondentEnterEnum;
import com.skyeye.common.enumeration.FlowableStateEnum;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.common.util.CalculationUtil;
import com.skyeye.common.util.DateUtil;
import com.skyeye.constants.ErpConstants;
import com.skyeye.crm.service.ICustomerService;
import com.skyeye.crm.service.IOpportunityService;
import com.skyeye.entity.ErpOrderItem;
import com.skyeye.exception.CustomException;
import com.skyeye.material.classenum.MaterialInOrderType;
import com.skyeye.material.service.MaterialNormsService;
import com.skyeye.material.service.MaterialService;
import com.skyeye.organization.service.IDepmentService;
import com.skyeye.quotation.classenum.PriceSource;
import com.skyeye.quotation.classenum.QuotationFromType;
import com.skyeye.quotation.dao.QuotationDao;
import com.skyeye.quotation.entity.Quotation;
import com.skyeye.quotation.entity.QuotationItem;
import com.skyeye.quotation.service.PriceStrategyService;
import com.skyeye.quotation.service.QuotationItemService;
import com.skyeye.quotation.service.QuotationService;
import com.skyeye.rest.project.service.IProProjectService;
import com.skyeye.seal.classenum.SealOrderFromType;
import com.skyeye.seal.entity.SalesOrder;
import com.skyeye.seal.service.SalesOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@SkyeyeService(name = "销售报价单", groupName = "销售模块", flowable = true, orderApproval = true)
public class QuotationServiceImpl extends SkyeyeBusinessServiceImpl<QuotationDao, Quotation> implements QuotationService {

    @Autowired
    private QuotationItemService quotationItemService;

    @Autowired
    private PriceStrategyService priceStrategyService;

    @Autowired
    private SalesOrderService salesOrderService;

    @Autowired
    private ICustomerService iCustomerService;

    @Autowired
    private IDepmentService iDepmentService;

    @Autowired
    private IOpportunityService iOpportunityService;

    @Autowired
    private IProProjectService iProProjectService;

    @Autowired
    private MaterialService materialService;

    @Autowired
    private MaterialNormsService materialNormsService;

    @Override
    public List<Map<String, Object>> queryPageDataList(InputObject inputObject) {
        List<Map<String, Object>> beans = super.queryPageDataList(inputObject);
        iCustomerService.setMationForMap(beans, "holderId", "holderMation");
        iDepmentService.setMationForMap(beans, "departmentId", "departmentMation");
        iAuthUserService.setMationForMap(beans, "salesman", "salesmanMation");
        iProProjectService.setMationForMap(beans, "projectId", "projectMation");
        List<Map<String, Object>> opportunityRows = beans.stream()
            .filter(bean -> isOpportunity(bean.get("fromTypeId")))
            .collect(Collectors.toList());
        iOpportunityService.setMationForMap(opportunityRows, "fromId", "fromMation");
        return beans;
    }

    @Override
    public Quotation getDataFromDb(String id) {
        Quotation entity = super.getDataFromDb(id);
        if (entity != null) {
            entity.setItemList(quotationItemService.selectByPId(id));
        }
        return entity;
    }

    @Override
    public Quotation selectById(String id) {
        Quotation entity = super.selectById(id);
        if (entity == null) {
            return null;
        }
        if (StrUtil.isNotBlank(entity.getHolderId())) {
            entity.setHolderMation(iCustomerService.queryDataMationById(entity.getHolderId()));
        }
        iDepmentService.setDataMation(entity, Quotation::getDepartmentId);
        iAuthUserService.setDataMation(entity, Quotation::getSalesman);
        iProProjectService.setDataMation(entity, Quotation::getProjectId);
        if (QuotationFromType.OPPORTUNITY.getKey().equals(entity.getFromTypeId())) {
            iOpportunityService.setDataMation(entity, Quotation::getFromId);
        }
        fillItemMation(entity.getItemList());
        return entity;
    }

    @Override
    public void validatorEntity(Quotation entity) {
        List<String> normsIds = entity.getItemList().stream().map(QuotationItem::getNormsId).distinct().collect(Collectors.toList());
        if (normsIds.size() != entity.getItemList().size()) {
            throw new CustomException("报价单中不允许存在重复的商品规格");
        }
    }

    @Override
    public void createPrepose(Quotation entity) {
        fillDefault(entity);
        calcAmount(entity);
    }

    @Override
    public void updatePrepose(Quotation entity) {
        fillDefault(entity);
        calcAmount(entity);
    }

    @Override
    protected void deletePostpose(String id) {
        quotationItemService.deleteByPId(id);
    }

    @Override
    public void writePostpose(Quotation entity, String userId) {
        quotationItemService.saveLinkList(entity.getId(), entity.getItemList());
        super.writePostpose(entity, userId);
    }

    @Override
    @Transactional(value = TRANSACTION_MANAGER_VALUE, rollbackFor = Exception.class)
    public void invalidQuotation(InputObject inputObject, OutputObject outputObject) {
        String id = inputObject.getParams().get("id").toString();
        Quotation quotation = selectById(id);
        if (quotation == null || !FlowableStateEnum.PASS.getKey().equals(quotation.getState())
            || StrUtil.isNotBlank(quotation.getToOrderId())) {
            throw new CustomException("状态错误，无法失效.");
        }
        quotation.setState(FlowableStateEnum.INVALID.getKey());
        updateById(quotation);
        refreshCache(id);
    }

    @Override
    @Transactional(value = TRANSACTION_MANAGER_VALUE, rollbackFor = Exception.class)
    public void insertQuotationToSalesOrder(InputObject inputObject, OutputObject outputObject) {
        String id = inputObject.getParams().get("id").toString();
        Quotation quotation = selectById(id);
        if (quotation == null || !FlowableStateEnum.PASS.getKey().equals(quotation.getState())
            || StrUtil.isNotBlank(quotation.getToOrderId()) || expired(quotation)) {
            throw new CustomException("状态错误，无法转销售订单.");
        }
        SalesOrder salesOrder = buildSalesOrder(quotation);
        String userId = inputObject.getLogParams().get("id").toString();
        String orderId = salesOrderService.createEntity(salesOrder, userId);
        quotation.setToOrderId(orderId);
        updateById(quotation);
        refreshCache(id);
        outputObject.setBean(salesOrderService.selectById(orderId));
        outputObject.settotal(CommonNumConstants.NUM_ONE);
    }

    private boolean isOpportunity(Object fromTypeId) {
        if (fromTypeId == null) {
            return false;
        }
        return String.valueOf(QuotationFromType.OPPORTUNITY.getKey()).equals(String.valueOf(fromTypeId));
    }

    private void fillDefault(Quotation entity) {
        if (entity.getFromTypeId() == null) {
            entity.setFromTypeId(QuotationFromType.MANUAL.getKey());
        }
    }

    private void calcAmount(Quotation entity) {
        String total = "0";
        for (QuotationItem item : entity.getItemList()) {
            if (StrUtil.isBlank(item.getPrice())) {
                Map<String, Object> suggest = priceStrategyService.calcSuggestPrice(entity.getHolderId(), item.getMaterialId(), item.getNormsId());
                item.setPrice(suggest.get("price").toString());
                item.setPriceSource(Integer.parseInt(suggest.get("priceSource").toString()));
            } else if (item.getPriceSource() == null) {
                item.setPriceSource(PriceSource.MANUAL.getKey());
            }
            String rate = StrUtil.blankToDefault(item.getTaxRate(), "0");
            String allPrice = CalculationUtil.multiply(item.getPrice(), StrUtil.blankToDefault(item.getOperNumber(), "0"), ErpConstants.NUM_AFTER_DOT);
            String taxRate = CalculationUtil.divide(rate, "100", 6);
            String taxMoney = CalculationUtil.multiply(allPrice, taxRate, ErpConstants.NUM_AFTER_DOT);
            String taxTotal = CalculationUtil.add(allPrice, taxMoney, ErpConstants.NUM_AFTER_DOT);
            item.setTotalPrice(allPrice);
            item.setTaxMoney(taxMoney);
            item.setTaxTotalPrice(taxTotal);
            total = CalculationUtil.add(total, taxTotal, ErpConstants.NUM_AFTER_DOT);
        }
        total = CalculationUtil.subtract(total, entity.getDiscountMoney(), ErpConstants.NUM_AFTER_DOT);
        entity.setTotalPrice(total);
    }

    private boolean expired(Quotation quotation) {
        if (StrUtil.isBlank(quotation.getValidUntil())) {
            return false;
        }
        String until = quotation.getValidUntil().length() >= 10 ? quotation.getValidUntil().substring(0, 10) : quotation.getValidUntil();
        return until.compareTo(DateUtil.getYmdTimeAndToString()) < 0;
    }

    private SalesOrder buildSalesOrder(Quotation quotation) {
        SalesOrder salesOrder = new SalesOrder();
        salesOrder.setHolderId(quotation.getHolderId());
        salesOrder.setHolderKey(StrUtil.blankToDefault(quotation.getHolderKey(), CorrespondentEnterEnum.CUSTOM.getKey()));
        salesOrder.setProjectId(quotation.getProjectId());
        salesOrder.setOperTime(StrUtil.blankToDefault(quotation.getOperTime(), DateUtil.getYmdTimeAndToString()));
        salesOrder.setSalesman(quotation.getSalesman());
        salesOrder.setDiscount(quotation.getDiscount());
        salesOrder.setDiscountMoney(quotation.getDiscountMoney());
        salesOrder.setTotalPrice(quotation.getTotalPrice());
        salesOrder.setRemark(quotation.getRemark());
        salesOrder.setFromId(quotation.getId());
        salesOrder.setFromTypeId(SealOrderFromType.QUOTATION.getKey());
        salesOrder.setPayType("0");
        List<ErpOrderItem> items = new ArrayList<>();
        for (QuotationItem item : quotation.getItemList()) {
            ErpOrderItem orderItem = new ErpOrderItem();
            orderItem.setMaterialId(item.getMaterialId());
            orderItem.setNormsId(item.getNormsId());
            orderItem.setOperNumber(item.getOperNumber());
            orderItem.setUnitPrice(item.getPrice());
            orderItem.setTaxRate(StrUtil.blankToDefault(item.getTaxRate(), "0"));
            String rate = CalculationUtil.divide(orderItem.getTaxRate(), "100", 6);
            String taxUnit = CalculationUtil.add(item.getPrice(), CalculationUtil.multiply(item.getPrice(), rate, ErpConstants.NUM_AFTER_DOT), ErpConstants.NUM_AFTER_DOT);
            orderItem.setTaxUnitPrice(taxUnit);
            orderItem.setAllPrice(item.getTotalPrice());
            orderItem.setTaxMoney(item.getTaxMoney());
            orderItem.setTaxLastMoney(item.getTaxTotalPrice());
            orderItem.setMType(MaterialInOrderType.GENERAL.getKey());
            orderItem.setQualityInspection(OrderItemQualityInspectionType.NOT_NEED_QUALITYINS_INS.getKey());
            orderItem.setRemark(item.getRemark());
            items.add(orderItem);
        }
        salesOrder.setErpOrderItemList(items);
        return salesOrder;
    }

    private void fillItemMation(List<QuotationItem> items) {
        if (CollectionUtil.isEmpty(items)) {
            return;
        }
        materialService.setDataMation(items, QuotationItem::getMaterialId);
        materialNormsService.setDataMation(items, QuotationItem::getNormsId);
        items.forEach(item -> item.setPriceSourceMation(PriceSource.getMation(item.getPriceSource())));
    }
}
