/*******************************************************************************
 * Copyright 卫志强 QQ：598748873@qq.com Inc. All rights reserved. 开源地址：https://gitee.com/doc_wei01/skyeye
 ******************************************************************************/

package com.skyeye.depot.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.google.common.base.Joiner;
import com.skyeye.annotation.service.SkyeyeService;
import com.skyeye.annotation.tenant.IgnoreTenant;
import com.skyeye.base.business.service.impl.SkyeyeBusinessServiceImpl;
import com.skyeye.common.constans.CommonCharConstants;
import com.skyeye.common.constans.CommonConstants;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.enumeration.DeleteFlagEnum;
import com.skyeye.common.enumeration.FlowableChildStateEnum;
import com.skyeye.common.enumeration.FlowableStateEnum;
import com.skyeye.common.enumeration.IsDefaultEnum;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.common.tenant.context.TenantContext;
import com.skyeye.common.util.mybatisplus.MybatisPlusUtil;
import com.skyeye.depot.classenum.DepotPutOutType;
import com.skyeye.depot.dao.ErpDepotDao;
import com.skyeye.depot.entity.Depot;
import com.skyeye.depot.service.ErpDepotService;
import com.skyeye.inventory.classenum.InventoryChildState;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @ClassName: ErpDepotServiceImpl
 * @Description: 仓库信息管理服务类
 * @author: skyeye云系列--卫志强
 * @date: 2021/7/6 22:46
 * @Copyright: 2021 https://gitee.com/doc_wei01/skyeye Inc. All rights reserved.
 * 注意：本内容仅限购买后使用.禁止私自外泄以及用于其他的商业目的
 */
@Service
@SkyeyeService(name = "仓库管理", groupName = "仓库管理", allowDynamicAttrKey = false)
public class ErpDepotServiceImpl extends SkyeyeBusinessServiceImpl<ErpDepotDao, Depot> implements ErpDepotService {

    private static final int TREND_DAYS = 7;

    @Value("${skyeye.tenant.enable}")
    private boolean tenantEnable;

    /**
     * 企业仓列表：排除个人门店商家仓（store_id 有值）
     */
    @Override
    public QueryWrapper<Depot> getQueryWrapper(CommonPageInfo commonPageInfo) {
        QueryWrapper<Depot> queryWrapper = super.getQueryWrapper(commonPageInfo);
        queryWrapper.and(w -> w.isNull(MybatisPlusUtil.toColumns(Depot::getStoreId))
            .or().eq(MybatisPlusUtil.toColumns(Depot::getStoreId), StrUtil.EMPTY));
        return queryWrapper;
    }

    @Override
    public List<Map<String, Object>> queryPageDataList(InputObject inputObject) {
        List<Map<String, Object>> beans = super.queryPageDataList(inputObject);
        iSysDictDataService.setNameForMap(beans, "typeId", "typeName");
        return beans;
    }

    @Override
    protected void writePostpose(Depot entity, String userId) {
        if (entity.getIsDefault() != null && entity.getIsDefault().equals(IsDefaultEnum.IS_DEFAULT.getKey())) {
            // 企业仓设默认时，只清其他企业仓的默认标记（不含个人门店商家仓）
            QueryWrapper<Depot> queryWrapper = new QueryWrapper<>();
            queryWrapper.ne(CommonConstants.ID, entity.getId());
            queryWrapper.eq(MybatisPlusUtil.toColumns(Depot::getIsDefault), IsDefaultEnum.IS_DEFAULT.getKey());
            queryWrapper.eq(MybatisPlusUtil.toColumns(Depot::getDeleteFlag), DeleteFlagEnum.NOT_DELETE.getKey());
            queryWrapper.and(w -> w.isNull(MybatisPlusUtil.toColumns(Depot::getStoreId))
                .or().eq(MybatisPlusUtil.toColumns(Depot::getStoreId), StrUtil.EMPTY));
            Depot defaultDepot = getOne(queryWrapper, false);

            UpdateWrapper<Depot> updateWrapper = new UpdateWrapper<>();
            updateWrapper.ne(CommonConstants.ID, entity.getId());
            updateWrapper.eq(MybatisPlusUtil.toColumns(Depot::getDeleteFlag), DeleteFlagEnum.NOT_DELETE.getKey());
            updateWrapper.and(w -> w.isNull(MybatisPlusUtil.toColumns(Depot::getStoreId))
                .or().eq(MybatisPlusUtil.toColumns(Depot::getStoreId), StrUtil.EMPTY));
            updateWrapper.set(MybatisPlusUtil.toColumns(Depot::getIsDefault), IsDefaultEnum.NOT_DEFAULT.getKey());
            update(updateWrapper);

            if (defaultDepot != null) {
                refreshCache(defaultDepot.getId());
            }
        }
    }

    @Override
    public Depot selectById(String id) {
        Depot depot = super.selectById(id);
        if (depot != null && CollectionUtil.isNotEmpty(depot.getPrincipal())) {
            depot.setPrincipalMation(iAuthUserService.queryDataMationByIds(
                Joiner.on(CommonCharConstants.COMMA_MARK).join(depot.getPrincipal())));
        }
        return depot;
    }

    @Override
    public List<Depot> selectByIds(String... ids) {
        List<Depot> depots = super.selectByIds(ids);
        List<String> principalIds = depots.stream()
            .filter(bean -> CollectionUtil.isNotEmpty(bean.getPrincipal()))
            .flatMap(norms -> norms.getPrincipal().stream()).distinct().collect(Collectors.toList());
        Map<String, Map<String, Object>> userMap = iAuthUserService.queryDataMationForMapByIds(Joiner.on(CommonCharConstants.COMMA_MARK).join(principalIds));
        depots.forEach(depot -> {
            if (CollectionUtil.isEmpty(depot.getPrincipal())) {
                return;
            }
            List<Map<String, Object>> userMation = new ArrayList<>();
            depot.getPrincipal().forEach(principalId -> {
                if (!userMap.containsKey(principalId)) {
                    return;
                }
                userMation.add(userMap.get(principalId));
            });
            depot.setPrincipalMation(userMation);
        });
        return depots;
    }

    @Override
    public void queryAllStoreHouseList(InputObject inputObject, OutputObject outputObject) {
        Map<String, Object> params = inputObject.getParams();
        String enabled = params.get("enabled").toString();
        QueryWrapper<Depot> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(MybatisPlusUtil.toColumns(Depot::getDeleteFlag), DeleteFlagEnum.NOT_DELETE.getKey());
        queryWrapper.and(w -> w.isNull(MybatisPlusUtil.toColumns(Depot::getStoreId))
            .or().eq(MybatisPlusUtil.toColumns(Depot::getStoreId), StrUtil.EMPTY));
        if (StrUtil.isNotBlank(enabled)) {
            queryWrapper.eq(MybatisPlusUtil.toColumns(Depot::getEnabled), enabled);
        }
        queryWrapper.orderByAsc(MybatisPlusUtil.toColumns(Depot::getIsDefault));
        List<Depot> depotList = list(queryWrapper);
        outputObject.setBeans(depotList);
        outputObject.settotal(depotList.size());
    }

    @Override
    public void queryStoreHouseListByCurrentUserId(InputObject inputObject, OutputObject outputObject) {
        Map<String, Object> params = inputObject.getParams();
        String enabled = params.get("enabled").toString();
        String currentUserId = inputObject.getLogParams().get("id").toString();
        List<Depot> depotList = queryDepotListByChargePerson(currentUserId, enabled);
        outputObject.setBeans(depotList);
        outputObject.settotal(depotList.size());
    }

    @Override
    public List<Depot> queryDepotListByChargePerson(String userId, String enabled) {
        QueryWrapper<Depot> queryWrapper = new QueryWrapper<>();
        queryWrapper.apply("INSTR(CONCAT(',', REPLACE(REPLACE(" + MybatisPlusUtil.toColumns(Depot::getPrincipal) + ", '[', ''), ']', ''), ','), CONCAT(',\"', {0}, '\",'))", userId);
        queryWrapper.eq(MybatisPlusUtil.toColumns(Depot::getDeleteFlag), DeleteFlagEnum.NOT_DELETE.getKey());
        queryWrapper.and(w -> w.isNull(MybatisPlusUtil.toColumns(Depot::getStoreId))
            .or().eq(MybatisPlusUtil.toColumns(Depot::getStoreId), StrUtil.EMPTY));
        if (StrUtil.isNotBlank(enabled)) {
            queryWrapper.eq(MybatisPlusUtil.toColumns(Depot::getEnabled), enabled);
        }
        queryWrapper.orderByAsc(MybatisPlusUtil.toColumns(Depot::getIsDefault));
        List<Depot> depotList = list(queryWrapper);
        return depotList;
    }

    /**
     * 仓库工作台首页概览。
     * 返回本月入库/出库数量、近 7 天出入库趋势、本月盘点完成率。
     * 出入库仅统计审核通过单据；数量来自 erp_depotitem.oper_number，按单据日期 oper_time 汇总。
     */
    @Override
    @IgnoreTenant
    public void queryDepotWorkbenchOverview(InputObject inputObject, OutputObject outputObject) {
        String depotId = inputObject.getParams().get("depotId").toString();
        // 租户开启时手动带上 tenantId（本方法 IgnoreTenant，SQL 自行过滤）
        String tenantId = tenantEnable ? TenantContext.getTenantId() : StrUtil.EMPTY;
        String passState = FlowableStateEnum.PASS.getKey();
        Integer putType = DepotPutOutType.PUT.getKey();
        Integer outType = DepotPutOutType.OUT.getKey();

        // ---------- 1. 本月入库 / 出库数量 ----------
        BigDecimal monthIn = BigDecimal.ZERO;
        BigDecimal monthOut = BigDecimal.ZERO;
        List<Map<String, Object>> monthRows = skyeyeBaseMapper.queryMonthPutOutQty(depotId, passState, putType, outType, tenantId);
        if (CollectionUtil.isNotEmpty(monthRows)) {
            for (Map<String, Object> row : monthRows) {
                Integer type = NumberUtil.parseInt(String.valueOf(row.get("type")), -1);
                BigDecimal qty = toDecimal(row.get("qty"));
                if (putType.equals(type)) {
                    monthIn = qty;
                } else if (outType.equals(type)) {
                    monthOut = qty;
                }
            }
        }

        // ---------- 2. 近 7 天出入库趋势（按日补齐，无数据日为 0） ----------
        Map<String, BigDecimal> inByDay = new HashMap<>();
        Map<String, BigDecimal> outByDay = new HashMap<>();
        List<Map<String, Object>> trendRows = skyeyeBaseMapper.queryRecentPutOutTrend(
            depotId, passState, putType, outType, TREND_DAYS, tenantId);
        if (CollectionUtil.isNotEmpty(trendRows)) {
            for (Map<String, Object> row : trendRows) {
                String day = String.valueOf(row.get("day"));
                Integer type = NumberUtil.parseInt(String.valueOf(row.get("type")), -1);
                BigDecimal qty = toDecimal(row.get("qty"));
                if (putType.equals(type)) {
                    inByDay.put(day, qty);
                } else if (outType.equals(type)) {
                    outByDay.put(day, qty);
                }
            }
        }
        DateTimeFormatter dayFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter labelFmt = DateTimeFormatter.ofPattern("MM-dd");
        List<Map<String, Object>> trendDays = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = TREND_DAYS - 1; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            String dayKey = date.format(dayFmt);
            Map<String, Object> item = new HashMap<>();
            item.put("day", dayKey);
            item.put("label", date.format(labelFmt));
            item.put("inQty", inByDay.getOrDefault(dayKey, BigDecimal.ZERO));
            item.put("outQty", outByDay.getOrDefault(dayKey, BigDecimal.ZERO));
            trendDays.add(item);
        }

        // ---------- 3. 本月盘点进度（按盘点子单 plan_start_time 落在本月） ----------
        // done=已盘完成；doing=审核通过待盘；todo=草稿/审批中
        long done = 0L;
        long todo = 0L;
        long doing = 0L;
        List<Map<String, Object>> inventoryRows = skyeyeBaseMapper.queryMonthInventoryStateCount(depotId, tenantId);
        if (CollectionUtil.isNotEmpty(inventoryRows)) {
            for (Map<String, Object> row : inventoryRows) {
                String state = String.valueOf(row.get("state"));
                long cnt = NumberUtil.parseLong(String.valueOf(row.get("cnt")), 0L);
                if (InventoryChildState.COMPLATE.getKey().equals(state)) {
                    done += cnt;
                } else if (FlowableChildStateEnum.ADEQUATE.getKey().equals(state)) {
                    doing += cnt;
                } else if (FlowableChildStateEnum.DRAFT.getKey().equals(state)
                    || FlowableChildStateEnum.IN_EXAMINE.getKey().equals(state)) {
                    todo += cnt;
                }
            }
        }
        long inventoryTotal = done + todo + doing;
        int rate = 0;
        if (inventoryTotal > 0) {
            // 完成率 = 已盘 / (已盘 + 未盘 + 盘点中)，四舍五入取整
            rate = BigDecimal.valueOf(done)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(inventoryTotal), 0, RoundingMode.HALF_UP)
                .intValue();
        }

        // ---------- 4. 组装返回 ----------
        Map<String, Object> bean = new HashMap<>();
        bean.put("monthIn", monthIn);
        bean.put("monthOut", monthOut);
        bean.put("trendDays", trendDays);
        Map<String, Object> inventory = new HashMap<>();
        inventory.put("done", done);
        inventory.put("todo", todo);
        inventory.put("doing", doing);
        inventory.put("rate", rate);
        bean.put("inventory", inventory);
        outputObject.setBean(bean);
        outputObject.settotal(1);
    }

    private BigDecimal toDecimal(Object val) {
        if (val == null) {
            return BigDecimal.ZERO;
        }
        return NumberUtil.toBigDecimal(String.valueOf(val));
    }

}
