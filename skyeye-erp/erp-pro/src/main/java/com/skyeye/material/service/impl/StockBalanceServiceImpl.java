package com.skyeye.material.service.impl;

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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 库存余额只查询，不另建余额表，分页方式和库存预警 material017 一样。
 * 现存 = 初始库存(INIT) + 单据库存(ORDER)，落在真实仓库上。
 * 占用/在途落在规格虚拟仓（已分配量/在途物料），销售/采购订单本身无仓库，按规格汇总、不按仓库拆。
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
        // 现存按真实仓；占用/在途读规格虚拟仓，订单无仓库不能挂到某一仓
        query.put("initType", MaterialNormsStockType.INIT_STOCK.getKey());
        query.put("orderType", MaterialNormsStockType.ORDER_STOCK.getKey());
        query.put("allocatedType", MaterialNormsStockType.ALLOCATED_STOCK.getKey());
        query.put("inTransitType", MaterialNormsStockType.IN_TRANSIT_STOCK.getKey());
        query.put("shortageState", StockWarnState.SHORTAGE.getKey());
        query.put("normalState", StockWarnState.NORMAL.getKey());
        if (tenantEnable) {
            query.put("tenantId", TenantContext.getTenantId());
        }
        // PageHelper 包住下一条 SQL，数据库里就只取当前页
        Page pages = PageHelper.startPage(pageInfo.getPage(), pageInfo.getLimit());
        List<Map<String, Object>> rows = materialNormsStockDao.queryStockBalanceList(query);
        outputObject.setBeans(rows);
        outputObject.settotal(pages.getTotal());
    }
}
