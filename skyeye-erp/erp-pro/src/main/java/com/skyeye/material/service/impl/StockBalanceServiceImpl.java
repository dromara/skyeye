package com.skyeye.material.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.skyeye.annotation.tenant.IgnoreTenant;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.enumeration.DeleteFlagEnum;
import com.skyeye.common.enumeration.EnableEnum;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.common.tenant.context.TenantContext;
import com.skyeye.material.classenum.MaterialNormsStockType;
import com.skyeye.material.classenum.StockWarnState;
import com.skyeye.material.dao.MaterialNormsStockDao;
import com.skyeye.material.service.StockBalanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 库存余额只查询，不另建余额表。
 * 菜单入口分页与商品信息对齐：未删除商品都计入，无库存也展开规格（现存 0）。
 * 仓库工作台仍按存放范围 / 启用商品筛。
 * 现存 = INIT + ORDER；占用/在途 = 规格虚拟仓。
 */
@Service
public class StockBalanceServiceImpl implements StockBalanceService {

    @Value("${skyeye.tenant.enable}")
    private boolean tenantEnable;

    @Autowired
    private MaterialNormsStockDao materialNormsStockDao;

    @Override
    @IgnoreTenant
    public void queryBalanceToList(InputObject inputObject, OutputObject outputObject) {
        queryBalance(inputObject.getParams(CommonPageInfo.class), outputObject);
    }

    private void queryBalance(CommonPageInfo pageInfo, OutputObject outputObject) {
        String depotId = pageInfo.getCustomParamsMapStr("depotId");
        String scope = pageInfo.getCustomParamsMapStr("scope");
        Map<String, Object> query = new HashMap<>();
        query.put("depotId", depotId);
        query.put("scope", scope);
        query.put("keyword", StrUtil.trim(pageInfo.getKeyword()));
        query.put("typeId", pageInfo.getTypeId());
        query.put("deleteFlag", DeleteFlagEnum.NOT_DELETE.getKey());
        query.put("enabled", EnableEnum.ENABLE_USING.getKey());
        query.put("initType", MaterialNormsStockType.INIT_STOCK.getKey());
        query.put("orderType", MaterialNormsStockType.ORDER_STOCK.getKey());
        query.put("allocatedType", MaterialNormsStockType.ALLOCATED_STOCK.getKey());
        query.put("inTransitType", MaterialNormsStockType.IN_TRANSIT_STOCK.getKey());
        query.put("shortageState", StockWarnState.SHORTAGE.getKey());
        query.put("normalState", StockWarnState.NORMAL.getKey());
        if (tenantEnable) {
            query.put("tenantId", TenantContext.getTenantId());
        }
        // 菜单且未按预警筛：按全部未删除商品分页，与商品信息条数对齐
        boolean workbench = StrUtil.isNotBlank(depotId)
            && (StrUtil.equals("all", scope) || StrUtil.equals("depot", scope));
        boolean pageAllMaterials = !workbench && StrUtil.isBlank(pageInfo.getTypeId());
        if (pageAllMaterials) {
            query.put("pageAllMaterials", true);
        } else if (!workbench) {
            // 菜单 + 预警筛选：展开零库存行再按预警状态聚商品
            query.put("expandAllNorms", true);
        }
        Page pages = PageHelper.startPage(pageInfo.getPage(), pageInfo.getLimit());
        List<Map<String, Object>> materials = materialNormsStockDao.queryStockBalanceMaterialIds(query);
        PageHelper.clearPage();
        if (CollectionUtil.isEmpty(materials)) {
            outputObject.setBeans(Collections.emptyList());
            outputObject.settotal(pages.getTotal());
            return;
        }
        List<String> materialIds = materials.stream()
            .map(row -> String.valueOf(row.get("materialId")))
            .filter(StrUtil::isNotBlank)
            .collect(Collectors.toList());
        query.put("materialIds", materialIds);
        // 仅看当前仓库：明细继续走存放商品过滤；其它入口展开本页商品全部规格（无库存现存=0）
        if (!StrUtil.equals("depot", scope)) {
            query.put("expandAllNorms", true);
        }
        query.remove("pageAllMaterials");
        List<Map<String, Object>> rows = materialNormsStockDao.queryStockBalanceList(query);
        outputObject.setBeans(rows);
        outputObject.settotal(pages.getTotal());
    }
}
