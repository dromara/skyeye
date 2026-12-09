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
 * 分页按商品计：先取当前页商品 id，再查出这些商品下全部规格/仓库明细。
 * 现存 = INIT + ORDER（真实仓）；占用/在途 = 规格虚拟仓，不按仓库拆。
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
        // 仓库工作台把当前仓库放在 customParamsMap.depotId。菜单入口不传，才查全部仓库。
        Map<String, Object> query = new HashMap<>();
        query.put("depotId", pageInfo.getCustomParamsMapStr("depotId"));
        query.put("scope", pageInfo.getCustomParamsMapStr("scope"));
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
        // 一页 N 个商品；total 也是商品数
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
        // 明细展开这些商品下全部启用规格；无库存的规格现存按 0
        query.put("materialIds", materialIds);
        query.put("expandAllNorms", true);
        List<Map<String, Object>> rows = materialNormsStockDao.queryStockBalanceList(query);
        outputObject.setBeans(rows);
        outputObject.settotal(pages.getTotal());
    }
}
