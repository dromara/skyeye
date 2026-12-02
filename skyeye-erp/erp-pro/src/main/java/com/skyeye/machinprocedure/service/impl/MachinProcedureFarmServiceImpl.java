/*******************************************************************************
 * Copyright 卫志强 QQ：598748873@qq.com Inc. All rights reserved. 开源地址：https://gitee.com/doc_wei01/skyeye
 ******************************************************************************/

package com.skyeye.machinprocedure.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.skyeye.annotation.service.SkyeyeService;
import com.skyeye.base.business.service.impl.SkyeyeBusinessServiceImpl;
import com.skyeye.bom.entity.Bom;
import com.skyeye.bom.entity.BomChild;
import com.skyeye.bom.entity.BomProcedureConsumables;
import com.skyeye.bom.service.BomChildService;
import com.skyeye.bom.service.BomProcedureConsumablesService;
import com.skyeye.bom.service.BomService;
import com.skyeye.common.constans.CommonConstants;
import com.skyeye.common.constans.CommonNumConstants;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.enumeration.DeleteFlagEnum;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.common.util.CalculationUtil;
import com.skyeye.common.util.mybatisplus.MybatisPlusUtil;
import com.skyeye.constants.ErpConstants;
import com.skyeye.depot.classenum.DepotPutOutType;
import com.skyeye.exception.CustomException;
import com.skyeye.farm.entity.Farm;
import com.skyeye.farm.service.FarmService;
import com.skyeye.machin.entity.Machin;
import com.skyeye.machin.entity.MachinChild;
import com.skyeye.machin.entity.MachinPut;
import com.skyeye.machin.service.MachinPutService;
import com.skyeye.machin.service.MachinService;
import com.skyeye.machinprocedure.classenum.MachinProcedureFarmState;
import com.skyeye.machinprocedure.classenum.MachinProcedureState;
import com.skyeye.machinprocedure.dao.MachinProcedureFarmDao;
import com.skyeye.machinprocedure.entity.MachinProcedure;
import com.skyeye.machinprocedure.entity.MachinProcedureAccept;
import com.skyeye.machinprocedure.entity.MachinProcedureFarm;
import com.skyeye.machinprocedure.service.MachinProcedureAcceptService;
import com.skyeye.machinprocedure.service.MachinProcedureFarmService;
import com.skyeye.machinprocedure.service.MachinProcedureService;
import com.skyeye.material.classenum.MaterialNormsStockType;
import com.skyeye.material.service.MaterialNormsService;
import com.skyeye.material.service.MaterialService;
import com.skyeye.pick.service.DepartmentStockService;
import com.skyeye.procedure.entity.WorkProcedure;
import com.skyeye.procedure.service.WorkProcedureService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @ClassName: MachinProcedureFarmServiceImpl
 * @Description: 车间任务服务层
 * @author: skyeye云系列--卫志强
 * @date: 2024/6/24 19:08
 * @Copyright: 2024 https://gitee.com/doc_wei01/skyeye Inc. All rights reserved.
 * 注意：本内容仅限购买后使用.禁止私自外泄以及用于其他的商业目的
 */
@Service
@SkyeyeService(name = "车间任务", groupName = "车间任务")
public class MachinProcedureFarmServiceImpl extends SkyeyeBusinessServiceImpl<MachinProcedureFarmDao, MachinProcedureFarm> implements MachinProcedureFarmService {

    @Autowired
    private FarmService farmService;

    @Autowired
    private MachinService machinService;

    @Autowired
    private MachinProcedureService machinProcedureService;

    @Autowired
    private MachinProcedureAcceptService machinProcedureAcceptService;

    @Autowired
    private MachinPutService machinPutService;

    @Autowired
    private BomService bomService;

    @Autowired
    private BomProcedureConsumablesService bomProcedureConsumablesService;

    @Autowired
    private BomChildService bomChildService;

    @Autowired
    private MaterialService materialService;

    @Autowired
    private MaterialNormsService materialNormsService;

    @Autowired
    private WorkProcedureService workProcedureService;

    @Autowired
    private DepartmentStockService departmentStockService;

    @Override
    public QueryWrapper<MachinProcedureFarm> getQueryWrapper(CommonPageInfo commonPageInfo) {
        if (StrUtil.isEmpty(commonPageInfo.getType())) {
            throw new CustomException("type不能为空");
        }
        QueryWrapper<MachinProcedureFarm> queryWrapper = super.getQueryWrapper(commonPageInfo);
        if (StrUtil.equals(commonPageInfo.getType(), "farm")) {
            // 指定车间的任务
            queryWrapper.eq(MybatisPlusUtil.toColumns(MachinProcedureFarm::getFarmId), commonPageInfo.getObjectId());
        } else if (StrUtil.equals(commonPageInfo.getType(), "department")) {
            // 我所在部门的所有车间的任务
            String departmentId = InputObject.getLogParamsStatic().get("departmentId").toString();
            List<String> farmIdList = farmService.queryFarmIdListByDepartmentId(departmentId);
            queryWrapper.in(MybatisPlusUtil.toColumns(MachinProcedureFarm::getFarmId), farmIdList);
        } else if (StrUtil.equals(commonPageInfo.getType(), "all")) {
            // 所有任务
        }
        return queryWrapper;
    }

    @Override
    public List<Map<String, Object>> queryPageDataList(InputObject inputObject) {
        List<Map<String, Object>> beans = super.queryPageDataList(inputObject);
        farmService.setMationForMap(beans, "farmId", "farmMation");
        // 加工单子单据工序信息
        machinProcedureService.setMationForMap(beans, "machinProcedureId", "machinProcedureMation");
        // 获取加工单信息
        List<String> machinIds = beans.stream().map(bean -> MapUtil.getStr(bean, "machinId"))
            .filter(StrUtil::isNotEmpty).distinct().collect(Collectors.toList());
        Map<String, Machin> machinMap = machinService.selectMapByIds(machinIds);
        // 批量查询各加工单的工序，构建 (machinId, childId, bomChildId, wayProcedureId, orderBy) -> state，用于批量判断前序是否完工
        Map<String, Map<String, MachinProcedure>> procedureMapByMachinId = machinProcedureService.queryMachinProcedureMapByMachinIds(machinIds);
        Map<String, Integer> procedureStateByKey = buildProcedureStateKeyMap(procedureMapByMachinId);
        Map<String, List<MachinProcedure>> procedureByChild = groupProceduresByChild(procedureMapByMachinId);
        // 判断是否是最后一条工序；判断前序工序是否已完工（当前工序是否可执行）
        beans.forEach(bean -> {
            String machinId = MapUtil.getStr(bean, "machinId");
            bean.put("machinMation", machinMap.get(machinId));
            Map<String, Object> machinProcedureMation = (Map<String, Object>) bean.get("machinProcedureMation");
            if (MapUtil.isNotEmpty(machinProcedureMation)) {
                String childId = MapUtil.getStr(machinProcedureMation, "childId");
                String bomChildId = MapUtil.getStr(machinProcedureMation, "bomChildId");
                String wayProcedureId = MapUtil.getStr(machinProcedureMation, "wayProcedureId");
                String materialId = MapUtil.getStr(machinProcedureMation, "materialId");
                String normsId = MapUtil.getStr(machinProcedureMation, "normsId");
                String procedureId = MapUtil.getStr(machinProcedureMation, "procedureId");
                Boolean isLastProcedure = machinService.checkIsLastProcedure(machinMap.get(machinId), childId, bomChildId, wayProcedureId,
                    materialId, normsId, procedureId);
                bean.put("isLastProcedure", isLastProcedure);
                // 前序工序是否已完工：根据批量查出的工序状态在内存中判断，不再循环内查库
                boolean canExecute = resolveCanExecute(procedureStateByKey, machinId, machinProcedureMation);
                bean.put("canExecute", canExecute);
                bean.put("procedureRoute", buildVisibleRoute(procedureByChild, machinId, childId, bomChildId, wayProcedureId,
                    procedureId, machinProcedureMation.get("orderBy")));
            } else {
                bean.put("isLastProcedure", false);
                bean.put("canExecute", false);
                bean.put("procedureRoute", Collections.emptyList());
            }
        });
        return beans;
    }

    /**
     * 按加工单子件汇总工序，并补上工序名称。
     */
    private Map<String, List<MachinProcedure>> groupProceduresByChild(Map<String, Map<String, MachinProcedure>> procedureMapByMachinId) {
        List<MachinProcedure> allProcedures = new ArrayList<>();
        procedureMapByMachinId.values().forEach(map -> allProcedures.addAll(map.values()));
        if (CollectionUtil.isNotEmpty(allProcedures)) {
            workProcedureService.setDataMation(allProcedures, MachinProcedure::getProcedureId);
        }
        Map<String, List<MachinProcedure>> byChild = new HashMap<>();
        for (MachinProcedure proc : allProcedures) {
            String childKey = procedureChildKey(proc.getParentId(), proc.getChildId());
            byChild.computeIfAbsent(childKey, key -> new ArrayList<>()).add(proc);
        }
        return byChild;
    }

    /**
     * 当前工序所在路线。产品工序要把同子件下的 BOM 子件工序放在前面，这些子件工序就是它的前置工序。
     */
    private List<Map<String, Object>> buildVisibleRoute(Map<String, List<MachinProcedure>> procedureByChild, String machinId,
                                                        String childId, String bomChildId, String wayProcedureId,
                                                        String procedureId, Object orderByObj) {
        List<MachinProcedure> all = procedureByChild.getOrDefault(procedureChildKey(machinId, childId), Collections.emptyList());
        List<MachinProcedure> chain = new ArrayList<>();
        Comparator<MachinProcedure> byOrder = Comparator.comparing(proc -> proc.getOrderBy() == null ? 0 : proc.getOrderBy());
        if (StrUtil.isEmpty(bomChildId)) {
            List<MachinProcedure> bomProcedures = all.stream()
                .filter(proc -> StrUtil.isNotEmpty(proc.getBomChildId()))
                .sorted(Comparator.comparing((MachinProcedure proc) -> StrUtil.blankToDefault(proc.getBomChildId(), ""))
                    .thenComparing(byOrder))
                .collect(Collectors.toList());
            List<MachinProcedure> productProcedures = all.stream()
                .filter(proc -> StrUtil.isEmpty(proc.getBomChildId()) && StrUtil.equals(proc.getWayProcedureId(), wayProcedureId))
                .sorted(byOrder)
                .collect(Collectors.toList());
            chain.addAll(bomProcedures);
            chain.addAll(productProcedures);
        } else {
            all.stream()
                .filter(proc -> StrUtil.equals(proc.getBomChildId(), bomChildId) && StrUtil.equals(proc.getWayProcedureId(), wayProcedureId))
                .sorted(byOrder)
                .forEach(chain::add);
        }
        Integer orderBy = orderByObj instanceof Number ? ((Number) orderByObj).intValue() : null;
        List<Map<String, Object>> nodes = new ArrayList<>();
        for (MachinProcedure proc : chain) {
            Map<String, Object> node = new HashMap<>();
            node.put("orderBy", proc.getOrderBy());
            node.put("procedureId", proc.getProcedureId());
            node.put("state", proc.getState());
            WorkProcedure procedureMation = proc.getProcedureMation();
            node.put("name", procedureMation == null ? "" : procedureMation.getName());
            boolean sameProcedure = StrUtil.equals(proc.getProcedureId(), procedureId);
            boolean sameOrder = orderBy == null || ObjectUtil.equal(proc.getOrderBy(), orderBy);
            boolean sameBomChild = StrUtil.equals(StrUtil.blankToDefault(proc.getBomChildId(), ""), StrUtil.blankToDefault(bomChildId, ""));
            node.put("current", sameProcedure && sameOrder && sameBomChild);
            nodes.add(node);
        }
        return nodes;
    }

    private static String procedureChildKey(String machinId, String childId) {
        return (machinId != null ? machinId : "") + "|" + (childId != null ? childId : "");
    }

    /**
     * 批量查询加工单工序，构建 (machinId, childId, bomChildId, wayProcedureId, orderBy) -> state 映射
     */
    private Map<String, Integer> buildProcedureStateKeyMap(Map<String, Map<String, MachinProcedure>> procedureMapByMachinId) {
        Map<String, Integer> stateByKey = new HashMap<>();
        for (Map.Entry<String, Map<String, MachinProcedure>> entry : procedureMapByMachinId.entrySet()) {
            String machinId = entry.getKey();
            for (MachinProcedure proc : entry.getValue().values()) {
                String key = procedureStateKey(machinId, proc.getChildId(), proc.getBomChildId(), proc.getWayProcedureId(), proc.getOrderBy());
                stateByKey.put(key, proc.getState());
            }
        }
        return stateByKey;
    }

    private static String procedureStateKey(String machinId, String childId, String bomChildId, String wayProcedureId, Integer orderBy) {
        return (machinId != null ? machinId : "") + "|" + (childId != null ? childId : "") + "|"
            + (bomChildId != null ? bomChildId : "") + "|" + (wayProcedureId != null ? wayProcedureId : "") + "|" + (orderBy != null ? orderBy : "");
    }

    /**
     * 根据 MachinProcedure 及其顺序（orderBy）判断当前工序是否可执行。
     * 同一路线内：首道可执行；否则仅当上一道（orderBy-1）已部分/全部完工时可执行。
     * 产品路线（bomChildId 为空）：须在同子单下所有 BOM 子件工序全部完工后，产品工序才可执行（避免“只有一道产品工序”时子件未做也可执行）。
     */
    private boolean resolveCanExecute(Map<String, Integer> procedureStateByKey, String machinId, Map<String, Object> machinProcedureMation) {
        Object orderByObj = machinProcedureMation.get("orderBy");
        Integer orderBy = orderByObj instanceof Number ? ((Number) orderByObj).intValue() : null;
        String childId = MapUtil.getStr(machinProcedureMation, "childId");
        String bomChildId = MapUtil.getStr(machinProcedureMation, "bomChildId");
        String wayProcedureId = MapUtil.getStr(machinProcedureMation, "wayProcedureId");
        boolean isProductProcedure = StrUtil.isEmpty(bomChildId);

        if (orderBy == null || orderBy <= 0) {
            return true;
        }
        if (orderBy == 1) {
            if (isProductProcedure) {
                return isAllBomChildProceduresCompletedInMap(procedureStateByKey, machinId, childId);
            }
            return true;
        }
        int prevOrderBy = orderBy - 1;
        String prevKey = procedureStateKey(machinId, childId, bomChildId, wayProcedureId, prevOrderBy);
        Integer prevState = procedureStateByKey.get(prevKey);
        if (prevState == null) {
            return false;
        }
        return ObjectUtil.equal(prevState, MachinProcedureState.PARTIAL_COMPLETION.getKey())
            || ObjectUtil.equal(prevState, MachinProcedureState.ALL_COMPLETED.getKey());
    }

    /**
     * 判断同一子单下所有 BOM 子件工序（bomChildId 非空）是否均已全部完工。
     * key 格式：machinId|childId|bomChildId|wayProcedureId|orderBy，子件工序即第三段非空。
     */
    private boolean isAllBomChildProceduresCompletedInMap(Map<String, Integer> procedureStateByKey, String machinId, String childId) {
        String prefix = (machinId != null ? machinId : "") + "|" + (childId != null ? childId : "") + "|";
        Integer completed = MachinProcedureState.ALL_COMPLETED.getKey();
        for (Map.Entry<String, Integer> entry : procedureStateByKey.entrySet()) {
            String key = entry.getKey();
            if (!key.startsWith(prefix) || key.length() <= prefix.length()) {
                continue;
            }
            if (key.charAt(prefix.length()) == '|') {
                continue;
            }
            if (!ObjectUtil.equal(entry.getValue(), completed)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void createPrepose(MachinProcedureFarm entity) {
        Map<String, Object> business = BeanUtil.beanToMap(entity);
        String oddNumber = iCodeRuleService.getNextCodeByClassName(this.getClass().getName(), business);
        entity.setOddNumber(oddNumber);
        entity.setAcceptNum(CommonNumConstants.NUM_ZERO.toString());
        entity.setQualifiedNum(CommonNumConstants.NUM_ZERO.toString());
        entity.setReworkNum(CommonNumConstants.NUM_ZERO.toString());
        entity.setScrapNum(CommonNumConstants.NUM_ZERO.toString());
    }

    @Override
    public void createPrepose(List<MachinProcedureFarm> entity) {
        String serviceClassName = getServiceClassName();
        entity.forEach(bean -> {
            Map<String, Object> business = BeanUtil.beanToMap(bean);
            String oddNumber = iCodeRuleService.getNextCodeByClassName(serviceClassName, business);
            bean.setOddNumber(oddNumber);
            bean.setAcceptNum(CommonNumConstants.NUM_ZERO.toString());
            bean.setQualifiedNum(CommonNumConstants.NUM_ZERO.toString());
            bean.setReworkNum(CommonNumConstants.NUM_ZERO.toString());
            bean.setScrapNum(CommonNumConstants.NUM_ZERO.toString());
        });
    }

    @Override
    public MachinProcedureFarm selectById(String id) {
        MachinProcedureFarm machinProcedureFarm = super.selectById(id);
        farmService.setDataMation(machinProcedureFarm, MachinProcedureFarm::getFarmId);
        machinService.setDataMation(machinProcedureFarm, MachinProcedureFarm::getMachinId);
        machinProcedureService.setDataMation(machinProcedureFarm, MachinProcedureFarm::getMachinProcedureId);
        // 设置工序验收单信息
        Map<String, List<MachinProcedureAccept>> machinProcedureAcceptMap = machinProcedureAcceptService.queryMachinProcedureAcceptByMachinProcedureFarmId(id);
        List<MachinProcedureAccept> machinProcedureAccepts = machinProcedureAcceptMap.get(id);
        iAuthUserService.setName(machinProcedureAccepts, "createId", "createName");
        iAuthUserService.setName(machinProcedureAccepts, "lastUpdateId", "lastUpdateName");
        machinProcedureFarm.setMachinProcedureAcceptList(machinProcedureAccepts);
        // 设置加工入库单信息
        List<MachinPut> machinPutList = machinPutService.queryMachinPutByMachinProcedureFarmId(id);
        iAuthUserService.setName(machinProcedureAccepts, "createId", "createName");
        iAuthUserService.setName(machinProcedureAccepts, "lastUpdateId", "lastUpdateName");
        machinProcedureFarm.setMachinPutList(machinPutList);
        fillProcedureRoute(machinProcedureFarm);
        return machinProcedureFarm;
    }

    /**
     * 详情页补工序路线，口径与列表 queryPageDataList 一致。
     */
    private void fillProcedureRoute(MachinProcedureFarm farm) {
        MachinProcedure current = farm.getMachinProcedureMation();
        if (current == null || StrUtil.isEmpty(farm.getMachinId())) {
            farm.setProcedureRoute(Collections.emptyList());
            return;
        }
        Map<String, Map<String, MachinProcedure>> procedureMapByMachinId = machinProcedureService
            .queryMachinProcedureMapByMachinIds(Collections.singletonList(farm.getMachinId()));
        Map<String, List<MachinProcedure>> procedureByChild = groupProceduresByChild(procedureMapByMachinId);
        farm.setProcedureRoute(buildVisibleRoute(procedureByChild, farm.getMachinId(), current.getChildId(),
            current.getBomChildId(), current.getWayProcedureId(), current.getProcedureId(), current.getOrderBy()));
    }

    @Override
    public List<MachinProcedureFarm> selectByIds(String... ids) {
        List<MachinProcedureFarm> machinProcedureFarms = super.selectByIds(ids);
        farmService.setDataMation(machinProcedureFarms, MachinProcedureFarm::getFarmId);
        return machinProcedureFarms;
    }

    @Override
    public Map<String, List<MachinProcedureFarm>> queryMachinProcedureFarmMapByMachinId(String machinId) {
        QueryWrapper<MachinProcedureFarm> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(MybatisPlusUtil.toColumns(MachinProcedureFarm::getMachinId), machinId);
        List<MachinProcedureFarm> machinProcedureFarmList = list(queryWrapper);
        if (CollectionUtil.isEmpty(machinProcedureFarmList)) {
            return MapUtil.newHashMap();
        }
        // 设置车间的工序验收单信息
        List<String> ids = machinProcedureFarmList.stream().map(MachinProcedureFarm::getId).collect(Collectors.toList());
        Map<String, List<MachinProcedureAccept>> machinProcedureAcceptMap = machinProcedureAcceptService
            .queryMachinProcedureAcceptByMachinProcedureFarmId(ids.toArray(new String[]{}));
        machinProcedureFarmList.forEach(machinProcedureFarm -> {
            machinProcedureFarm.setMachinProcedureAcceptList(machinProcedureAcceptMap.get(machinProcedureFarm.getId()));
        });

        Map<String, List<MachinProcedureFarm>> machinProcedureFarmMap = machinProcedureFarmList.stream()
            .collect(Collectors.groupingBy(MachinProcedureFarm::getMachinProcedureId));
        return machinProcedureFarmMap;
    }

    @Override
    public Map<String, Map<String, List<MachinProcedureFarm>>> queryMachinProcedureFarmMapByMachinIds(List<String> machinIds) {
        if (CollectionUtil.isEmpty(machinIds)) {
            return Collections.emptyMap();
        }
        QueryWrapper<MachinProcedureFarm> queryWrapper = new QueryWrapper<>();
        queryWrapper.in(MybatisPlusUtil.toColumns(MachinProcedureFarm::getMachinId), machinIds);
        List<MachinProcedureFarm> machinProcedureFarmList = list(queryWrapper);
        if (CollectionUtil.isEmpty(machinProcedureFarmList)) {
            return MapUtil.newHashMap();
        }
        // 设置车间的工序验收单信息
        List<String> ids = machinProcedureFarmList.stream().map(MachinProcedureFarm::getId).collect(Collectors.toList());
        Map<String, List<MachinProcedureAccept>> machinProcedureAcceptMap = machinProcedureAcceptService
            .queryMachinProcedureAcceptByMachinProcedureFarmId(ids.toArray(new String[]{}));
        machinProcedureFarmList.forEach(machinProcedureFarm -> {
            machinProcedureFarm.setMachinProcedureAcceptList(machinProcedureAcceptMap.get(machinProcedureFarm.getId()));
        });
        Map<String, Map<String, List<MachinProcedureFarm>>> machinProcedureFarmMap = machinProcedureFarmList.stream()
            .collect(Collectors.groupingBy(MachinProcedureFarm::getMachinId, Collectors.groupingBy(MachinProcedureFarm::getMachinProcedureId)));
        return machinProcedureFarmMap;
    }

    @Override
    public void receiveMachinProcedureFarm(InputObject inputObject, OutputObject outputObject) {
        Map<String, Object> params = inputObject.getParams();
        String id = params.get("id").toString();
        String planStartTime = params.get("planStartTime").toString();
        String planEndTime = params.get("planEndTime").toString();
        MachinProcedureFarm machinProcedureFarm = selectById(id);
        if (StrUtil.equals(machinProcedureFarm.getState(), MachinProcedureFarmState.WAIT_RECEIVE.getKey())) {
            // 待接收的车间任务可以进行接收
            editStateById(id, MachinProcedureFarmState.WAIT_EXECUTED.getKey());
            // 修改计划时间
            UpdateWrapper<MachinProcedureFarm> updateWrapper = new UpdateWrapper<>();
            updateWrapper.eq(CommonConstants.ID, id);
            updateWrapper.set(MybatisPlusUtil.toColumns(MachinProcedureFarm::getPlanStartTime), planStartTime);
            updateWrapper.set(MybatisPlusUtil.toColumns(MachinProcedureFarm::getPlanEndTime), planEndTime);
            update(updateWrapper);

            // 计算所执行工序的耗材数量信息
            Map<String, BomChild> needConsumables = calculateProcedureConsumables(machinProcedureFarm);
            // 增加已分配库存，记录关联的加工单ID（使用加工单的部门ID）
            needConsumables.forEach((normsId, newPutNum) -> {
                departmentStockService.updateDepartmentStock(machinProcedureFarm.getMachinMation().getDepartmentId(), machinProcedureFarm.getFarmId(),
                    newPutNum.getMaterialId(), newPutNum.getNormsId(), newPutNum.getNeedNum(), DepotPutOutType.PUT.getKey(), MaterialNormsStockType.ALLOCATED_STOCK.getKey(), machinProcedureFarm.getMachinId());
            });
        }
    }

    /**
     * 计算所执行工序的耗材数量信息（按工序配置的耗材）
     *
     * @param machinProcedureFarm 车间任务
     */
    private Map<String, BomChild> calculateProcedureConsumables(MachinProcedureFarm machinProcedureFarm) {
        // 获取加工单工序信息
        MachinProcedure machinProcedure = machinProcedureFarm.getMachinProcedureMation();
        if (machinProcedure == null || StrUtil.isEmpty(machinProcedure.getProcedureId())) {
            // 如果没有工序ID，说明该工序不需要耗材
            return Collections.emptyMap();
        }

        // 获取加工单子单据信息
        String childId = machinProcedure.getChildId();
        MachinChild machinChild = machinProcedureFarm.getMachinMation().getMachinChildList().stream()
            .filter(child -> StrUtil.equals(child.getId(), childId)).findFirst().orElse(null);
        if (machinChild == null || StrUtil.isEmpty(machinChild.getBomId())) {
            // 如果没有BOM ID，无法计算耗材
            return Collections.emptyMap();
        }

        // 获取BOM信息
        Bom bom = bomService.selectById(machinChild.getBomId());
        if (bom == null) {
            return Collections.emptyMap();
        }

        // 获取车间任务的目标数量
        String targetNum = StrUtil.isEmpty(machinProcedureFarm.getTargetNum()) ? CommonNumConstants.NUM_ZERO.toString() : machinProcedureFarm.getTargetNum();
        if (CalculationUtil.compareTo(targetNum, CommonNumConstants.NUM_ZERO.toString(), ErpConstants.NUM_AFTER_DOT, RoundingMode.UP) <= 0) {
            return Collections.emptyMap();
        }

        // 计算单元比例 = 目标数量 / BOM制造数量
        String unitRatio = CalculationUtil.divide(targetNum, String.valueOf(bom.getMakeNum()), ErpConstants.NUM_AFTER_DOT, RoundingMode.UP);

        // 查询该工序配置的耗材列表
        List<BomProcedureConsumables> currentProcedureConsumables;
        if (StrUtil.isNotEmpty(machinProcedure.getBomChildId())) {
            // 如果是子件清单的工序，查询子件清单的耗材
            // 从BOM子件列表中找到对应的子件
            if (CollectionUtil.isEmpty(bom.getBomChildList())) {
                return Collections.emptyMap();
            }
            BomChild targetBomChild = bom.getBomChildList().stream()
                .filter(bomChild -> StrUtil.equals(bomChild.getId(), machinProcedure.getBomChildId()))
                .findFirst().orElse(null);
            if (targetBomChild == null) {
                return Collections.emptyMap();
            }
            // 查询子件清单的耗材，并过滤出匹配当前工序ID的耗材
            List<BomProcedureConsumables> bomChildConsumables = bomProcedureConsumablesService.queryListByBomChildId(targetBomChild.getId());
            currentProcedureConsumables = bomChildConsumables.stream()
                .filter(consumables -> StrUtil.equals(consumables.getProcedureId(), machinProcedure.getProcedureId()))
                .collect(Collectors.toList());
        } else {
            // 如果是BOM层的工序，查询BOM层的耗材（需要匹配procedureId）
            List<BomProcedureConsumables> bomLevelConsumables = bomProcedureConsumablesService.queryListByBomId(machinChild.getBomId());
            // 过滤出匹配当前工序ID的耗材
            currentProcedureConsumables = bomLevelConsumables.stream()
                .filter(consumables -> StrUtil.equals(consumables.getProcedureId(), machinProcedure.getProcedureId()))
                .collect(Collectors.toList());
        }

        if (CollectionUtil.isEmpty(currentProcedureConsumables)) {
            return Collections.emptyMap();
        }

        // 根据规格ID去重并合并所需数量
        Map<String, BomChild> consumablesMap = new HashMap<>();
        currentProcedureConsumables.forEach(consumables -> {
            // 计算实际需要数量 = 单元比例 * 耗材配置数量
            String actualNeedNum = CalculationUtil.multiply(unitRatio, consumables.getNeedNum(), ErpConstants.NUM_AFTER_DOT, RoundingMode.UP);

            String normsId = consumables.getNormsId();
            if (consumablesMap.containsKey(normsId)) {
                BomChild existBomChild = consumablesMap.get(normsId);
                String sum = CalculationUtil.add(
                    StrUtil.isEmpty(existBomChild.getNeedNum()) ? CommonNumConstants.NUM_ZERO.toString() : existBomChild.getNeedNum(),
                    actualNeedNum,
                    ErpConstants.NUM_AFTER_DOT, RoundingMode.UP);
                existBomChild.setNeedNum(sum);
            } else {
                BomChild newBomChild = new BomChild();
                newBomChild.setMaterialId(consumables.getMaterialId());
                newBomChild.setNormsId(consumables.getNormsId());
                newBomChild.setNeedNum(actualNeedNum);
                consumablesMap.put(normsId, newBomChild);
            }
        });

        return consumablesMap;
    }

    @Override
    public void receptionReceiveMachinProcedureFarm(InputObject inputObject, OutputObject outputObject) {
        String id = inputObject.getParams().get("id").toString();
        MachinProcedureFarm machinProcedureFarm = selectById(id);
        if (StrUtil.equals(machinProcedureFarm.getState(), MachinProcedureFarmState.WAIT_EXECUTED.getKey())) {
            // 待执行的车间任务可以进行反接收
            // 先判断是否有下达过工序验收单
            String num = machinProcedureAcceptService.calcAllNumByMachinProcedureFarmId(id);
            if (CalculationUtil.compareTo(num, CommonNumConstants.NUM_ZERO.toString(), ErpConstants.NUM_AFTER_DOT, RoundingMode.UP) > 0) {
                throw new CustomException("该车间任务已有工序验收单，不能进行反接收");
            }
            editStateById(id, MachinProcedureFarmState.WAIT_RECEIVE.getKey());
            // 修改计划时间
            UpdateWrapper<MachinProcedureFarm> updateWrapper = new UpdateWrapper<>();
            updateWrapper.eq(CommonConstants.ID, id);
            updateWrapper.set(MybatisPlusUtil.toColumns(MachinProcedureFarm::getPlanStartTime), StrUtil.EMPTY);
            updateWrapper.set(MybatisPlusUtil.toColumns(MachinProcedureFarm::getPlanEndTime), StrUtil.EMPTY);
            update(updateWrapper);

            // 计算所执行工序的耗材数量信息
            Map<String, BomChild> needConsumables = calculateProcedureConsumables(machinProcedureFarm);
            // 减少已分配库存，需要指定objectId以匹配对应的已分配库存（使用加工单的部门ID）
            needConsumables.forEach((normsId, newPutNum) -> {
                departmentStockService.updateDepartmentStock(machinProcedureFarm.getMachinMation().getDepartmentId(), machinProcedureFarm.getFarmId(),
                    newPutNum.getMaterialId(), newPutNum.getNormsId(), newPutNum.getNeedNum(), DepotPutOutType.OUT.getKey(), MaterialNormsStockType.ALLOCATED_STOCK.getKey(), machinProcedureFarm.getMachinId());
            });
        }
    }

    @Override
    public void editMachinProcedureFarmInfo(InputObject inputObject, OutputObject outputObject) {
        Map<String, Object> params = inputObject.getParams();
        String id = params.get("id").toString();
        MachinProcedureFarm farm = selectById(id);
        if (farm == null) {
            throw new CustomException("车间任务不存在");
        }
        String state = farm.getState();
        if (!MachinProcedureFarmState.WAIT_EXECUTED.getKey().equals(state)
            && !MachinProcedureFarmState.PARTIAL_COMPLETION.getKey().equals(state)) {
            throw new CustomException("仅待执行、部分完成的车间任务可修改信息");
        }
        String planStartTime = params.get("planStartTime").toString();
        String planEndTime = params.get("planEndTime").toString();
        UpdateWrapper<MachinProcedureFarm> uw = new UpdateWrapper<>();
        uw.eq(CommonConstants.ID, id);
        uw.set(MybatisPlusUtil.toColumns(MachinProcedureFarm::getPlanStartTime), planStartTime);
        uw.set(MybatisPlusUtil.toColumns(MachinProcedureFarm::getPlanEndTime), planEndTime);
        update(uw);
    }

    @Override
    public void editStateById(String id, String state) {
        UpdateWrapper<MachinProcedureFarm> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq(CommonConstants.ID, id);
        updateWrapper.set(MybatisPlusUtil.toColumns(MachinProcedureFarm::getState), state);
        update(updateWrapper);
        if (StrUtil.equals(state, MachinProcedureFarmState.PARTIAL_COMPLETION.getKey())) {
            // 部分完成
            MachinProcedureFarm machinProcedureFarm = selectById(id);
            machinProcedureService.editStateById(machinProcedureFarm.getMachinProcedureId(), MachinProcedureState.PARTIAL_COMPLETION.getKey());
        } else if (StrUtil.equals(state, MachinProcedureFarmState.ALL_COMPLETED.getKey())
            || StrUtil.equals(state, MachinProcedureFarmState.EXCESS_COMPLETED.getKey())) {
            // 全部完成/超额完成
            MachinProcedureFarm machinProcedureFarm = selectById(id);
            // 查询该工序下是否存在未接收/未执行/部分完成的车间任务
            List<String> stateList = Arrays.asList(new String[]{MachinProcedureFarmState.WAIT_RECEIVE.getKey(), MachinProcedureFarmState.WAIT_EXECUTED.getKey(),
                MachinProcedureFarmState.PARTIAL_COMPLETION.getKey()});
            QueryWrapper<MachinProcedureFarm> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq(MybatisPlusUtil.toColumns(MachinProcedureFarm::getMachinProcedureId), machinProcedureFarm.getMachinProcedureId());
            queryWrapper.in(MybatisPlusUtil.toColumns(MachinProcedureFarm::getState), stateList);
            long count = count(queryWrapper);
            if (count == 0) {
                machinProcedureService.editStateById(machinProcedureFarm.getMachinProcedureId(), MachinProcedureState.ALL_COMPLETED.getKey());
            } else {
                machinProcedureService.editStateById(machinProcedureFarm.getMachinProcedureId(), MachinProcedureState.PARTIAL_COMPLETION.getKey());
            }
        }
    }

    @Override
    public void deleteMachinProcedureFarmByMachinProcedureId(String machinProcedureId) {
        // 只删除未接收的
        QueryWrapper<MachinProcedureFarm> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(MybatisPlusUtil.toColumns(MachinProcedureFarm::getMachinProcedureId), machinProcedureId);
        queryWrapper.eq(MybatisPlusUtil.toColumns(MachinProcedureFarm::getState), MachinProcedureFarmState.WAIT_RECEIVE.getKey());
        remove(queryWrapper);
    }

    @Override
    public List<MachinProcedureFarm> queryMachinProcedureFarmByMachinProcedureId(String machinProcedureId) {
        QueryWrapper<MachinProcedureFarm> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(MybatisPlusUtil.toColumns(MachinProcedureFarm::getMachinProcedureId), machinProcedureId);
        queryWrapper.ne(MybatisPlusUtil.toColumns(MachinProcedureFarm::getState), MachinProcedureFarmState.WAIT_RECEIVE.getKey());
        List<MachinProcedureFarm> machinProcedureFarmList = list(queryWrapper);
        return machinProcedureFarmList;
    }

    @Override
    public List<MachinProcedureFarm> queryAllMachinProcedureFarmByMachinProcedureId(String machinProcedureId) {
        // 根据 加工单子单据工序id 查询所有车间任务
        QueryWrapper<MachinProcedureFarm> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(MybatisPlusUtil.toColumns(MachinProcedureFarm::getMachinProcedureId), machinProcedureId);
        List<MachinProcedureFarm> machinProcedureFarmList = list(queryWrapper);
        farmService.setDataMation(machinProcedureFarmList, MachinProcedureFarm::getFarmId);
        machinProcedureFarmList.forEach(machinProcedureFarm -> {
            machinProcedureFarm.setStateMation(MachinProcedureFarmState.getMation(machinProcedureFarm.getState()));
            machinProcedureFarm.setServiceClassName(getServiceClassName());
        });
        return machinProcedureFarmList;
    }

    @Override
    public void queryMachinProcedureFarmToInOrOutList(InputObject inputObject, OutputObject outputObject) {
        String id = inputObject.getParams().get("id").toString();
        // 查询车间任务
        MachinProcedureFarm machinProcedureFarm = selectById(id);
        // 加工单子单据id
        String machinChildId = machinProcedureFarm.getMachinProcedureMation().getChildId();
        // 加工单子单据信息
        MachinChild machinChild = machinProcedureFarm.getMachinMation().getMachinChildList().stream()
            .filter(bean -> StrUtil.equals(bean.getId(), machinChildId))
            .findFirst().orElse(null);
        if (machinChild == null) {
            throw new CustomException("该车间任务未关联加工单子单据或该加工单子单据不存在");
        }
        // 根据车间任务id查询已经生成加工入库单的商品数量
        Map<String, String> normsNumMap = machinPutService.calcMaterialNormsNumByFromId(id);
        // 计算剩余数量：车间任务安排的数量 - 已经生成的加工入库单的数量
        String operNumber = machinProcedureFarm.getTargetNum();
        String putNum = normsNumMap.getOrDefault(machinChild.getNormsId(), CommonNumConstants.NUM_ZERO.toString());
        if (StrUtil.isEmpty(putNum)) {
            putNum = CommonNumConstants.NUM_ZERO.toString();
        }
        String surplusNum = CalculationUtil.subtract(operNumber, putNum, ErpConstants.NUM_AFTER_DOT, RoundingMode.UP);
        if (CalculationUtil.compareTo(surplusNum, CommonNumConstants.NUM_ZERO.toString(), ErpConstants.NUM_AFTER_DOT, RoundingMode.UP) < 0) {
            surplusNum = CommonNumConstants.NUM_ZERO.toString();
        }
        machinChild.setOperNumber(surplusNum);

        Map<String, Object> result = new HashMap<>();
        result.put("erpOrderItemList", Arrays.asList(machinChild));
        result.put("farmId", machinProcedureFarm.getFarmId());
        outputObject.setBean(result);
        outputObject.settotal(CommonNumConstants.NUM_ONE);
    }

    @Override
    public void setOrderMationByFromId(List<Map<String, Object>> beans, String idKey, String mationKey) {
        if (CollectionUtil.isEmpty(beans)) {
            return;
        }
        List<String> ids = beans.stream().filter(bean -> !com.skyeye.common.util.MapUtil.checkKeyIsNull(bean, idKey))
            .map(bean -> bean.get(idKey).toString()).distinct().collect(Collectors.toList());
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }
        QueryWrapper<MachinProcedureFarm> queryWrapper = new QueryWrapper<>();
        queryWrapper.in(CommonConstants.ID, ids);
        List<MachinProcedureFarm> entityList = list(queryWrapper);
        Map<String, MachinProcedureFarm> entityMap = entityList.stream().collect(Collectors.toMap(MachinProcedureFarm::getId, bean -> bean));
        for (Map<String, Object> bean : beans) {
            if (!com.skyeye.common.util.MapUtil.checkKeyIsNull(bean, idKey)) {
                MachinProcedureFarm entity = entityMap.get(bean.get(idKey).toString());
                if (ObjectUtil.isEmpty(entity)) {
                    continue;
                }
                bean.put(mationKey, entity);
            }
        }
    }

    @Override
    public void addAcceptNumsById(String id, String acceptNum, String qualifiedNum, String reworkNum, String scrapNum) {
        // 查询当前记录
        MachinProcedureFarm entity = selectById(id);
        if (entity == null) {
            throw new CustomException("车间任务不存在");
        }

        UpdateWrapper<MachinProcedureFarm> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq(CommonConstants.ID, id);

        // 处理验收数量增量
        if (StrUtil.isNotEmpty(acceptNum)) {
            String currentAcceptNum = StrUtil.isEmpty(entity.getAcceptNum())
                ? CommonNumConstants.NUM_ZERO.toString()
                : entity.getAcceptNum();
            String newAcceptNum = CalculationUtil.add(currentAcceptNum, acceptNum, ErpConstants.NUM_AFTER_DOT, RoundingMode.UP);
            updateWrapper.set(MybatisPlusUtil.toColumns(MachinProcedureFarm::getAcceptNum), newAcceptNum);
        }

        // 处理合格数量增量
        if (StrUtil.isNotEmpty(qualifiedNum)) {
            String currentQualifiedNum = StrUtil.isEmpty(entity.getQualifiedNum())
                ? CommonNumConstants.NUM_ZERO.toString()
                : entity.getQualifiedNum();
            String newQualifiedNum = CalculationUtil.add(currentQualifiedNum, qualifiedNum, ErpConstants.NUM_AFTER_DOT, RoundingMode.UP);
            updateWrapper.set(MybatisPlusUtil.toColumns(MachinProcedureFarm::getQualifiedNum), newQualifiedNum);
        }

        // 处理返工数量增量
        if (StrUtil.isNotEmpty(reworkNum)) {
            String currentReworkNum = StrUtil.isEmpty(entity.getReworkNum())
                ? CommonNumConstants.NUM_ZERO.toString()
                : entity.getReworkNum();
            String newReworkNum = CalculationUtil.add(currentReworkNum, reworkNum, ErpConstants.NUM_AFTER_DOT, RoundingMode.UP);
            updateWrapper.set(MybatisPlusUtil.toColumns(MachinProcedureFarm::getReworkNum), newReworkNum);
        }

        // 处理报废数量增量
        if (StrUtil.isNotEmpty(scrapNum)) {
            String currentScrapNum = StrUtil.isEmpty(entity.getScrapNum())
                ? CommonNumConstants.NUM_ZERO.toString()
                : entity.getScrapNum();
            String newScrapNum = CalculationUtil.add(currentScrapNum, scrapNum, ErpConstants.NUM_AFTER_DOT, RoundingMode.UP);
            updateWrapper.set(MybatisPlusUtil.toColumns(MachinProcedureFarm::getScrapNum), newScrapNum);
        }

        // 执行更新
        update(updateWrapper);
    }

    @Override
    public void queryProcedureConsumablesByFarmId(InputObject inputObject, OutputObject outputObject) {
        Map<String, Object> params = inputObject.getParams();
        String id = params.get("id").toString();
        // 1. 获取车间任务信息
        MachinProcedureFarm machinProcedureFarm = selectById(id);
        if (machinProcedureFarm == null) {
            throw new CustomException("车间任务不存在");
        }

        // 2. 获取加工单子单据工序信息
        String machinProcedureId = machinProcedureFarm.getMachinProcedureId();
        MachinProcedure machinProcedure = machinProcedureService.selectById(machinProcedureId);
        if (machinProcedure == null) {
            throw new CustomException("加工单子单据工序不存在");
        }

        // 3. 获取工序ID和BOM子件ID
        String procedureId = machinProcedure.getProcedureId();
        String bomChildId = machinProcedure.getBomChildId();

        // 4. 获取车间任务的目标数量
        String targetNum = params.get("targetNum").toString();

        List<BomProcedureConsumables> consumablesList = new ArrayList<>();
        Bom bom = null;

        // 5. 查询BOM子件的工序耗材（如果bomChildId不为空）
        if (StrUtil.isNotEmpty(bomChildId)) {
            List<BomProcedureConsumables> bomChildConsumables = bomProcedureConsumablesService.queryListByBomChildId(bomChildId);
            if (CollectionUtil.isNotEmpty(bomChildConsumables)) {
                // 过滤出匹配当前工序ID的耗材
                bomChildConsumables.stream()
                    .filter(consumable -> StrUtil.equals(consumable.getProcedureId(), procedureId))
                    .forEach(consumablesList::add);
            }

            // 获取BOM信息（用于计算单元比例）
            BomChild bomChild = bomChildService.selectById(bomChildId);
            if (bomChild != null && StrUtil.isNotEmpty(bomChild.getBomId())) {
                bom = bomService.selectById(bomChild.getBomId());
            }
        } else {
            // 如果bomChildId为空，可能是BOM层主产品的工序，需要通过MachinChild获取bomId
            String childId = machinProcedure.getChildId();
            // 获取加工单信息
            String machinId = machinProcedureFarm.getMachinId();
            Machin machin = machinService.selectById(machinId);
            if (machin != null && CollectionUtil.isNotEmpty(machin.getMachinChildList())) {
                MachinChild machinChild = machin.getMachinChildList().stream()
                    .filter(child -> StrUtil.equals(child.getId(), childId))
                    .findFirst()
                    .orElse(null);
                if (machinChild != null && StrUtil.isNotEmpty(machinChild.getBomId())) {
                    // 查询BOM层面的工序耗材（如果bomId不为空）
                    List<BomProcedureConsumables> bomConsumables = bomProcedureConsumablesService.queryListByBomId(machinChild.getBomId());
                    if (CollectionUtil.isNotEmpty(bomConsumables)) {
                        // 过滤出匹配当前工序ID的耗材
                        bomConsumables.stream()
                            .filter(consumable -> StrUtil.equals(consumable.getProcedureId(), procedureId))
                            .forEach(consumablesList::add);
                    }
                    // 获取BOM信息（用于计算单元比例）
                    bom = bomService.selectById(machinChild.getBomId());
                }
            }
        }

        // 6. 根据目标数量计算耗材实际需要数量
        if (CollectionUtil.isNotEmpty(consumablesList) && bom != null && bom.getMakeNum() != null && bom.getMakeNum() > 0) {
            // 计算单元比例 = 目标数量 / BOM制造数量
            String unitRatio = CalculationUtil.divide(targetNum, String.valueOf(bom.getMakeNum()), ErpConstants.NUM_AFTER_DOT, RoundingMode.UP);

            // 为每个耗材计算实际需要数量
            consumablesList.forEach(consumable -> {
                if (StrUtil.isNotEmpty(consumable.getNeedNum())) {
                    // 计算实际需要数量 = 单元比例 * 耗材配置数量
                    String actualNeedNum = CalculationUtil.multiply(unitRatio, consumable.getNeedNum(), ErpConstants.NUM_AFTER_DOT, RoundingMode.UP);
                    // 直接修改needNum为实际需要数量，因为这是实际生产需要的数量
                    consumable.setNeedNum(actualNeedNum);
                }
            });
        }

        // 7. 设置耗材的商品、规格、工序信息
        if (CollectionUtil.isNotEmpty(consumablesList)) {
            materialService.setDataMation(consumablesList, BomProcedureConsumables::getMaterialId);
            materialNormsService.setDataMation(consumablesList, BomProcedureConsumables::getNormsId);
            workProcedureService.setDataMation(consumablesList, BomProcedureConsumables::getProcedureId);
        }

        outputObject.setBeans(consumablesList);
        outputObject.settotal(consumablesList.size());
    }

    @Override
    public void queryPendingAcceptNumByFarmId(InputObject inputObject, OutputObject outputObject) {
        String id = inputObject.getParams().get("id").toString();

        // 1. 获取车间任务信息
        MachinProcedureFarm machinProcedureFarm = selectById(id);
        if (machinProcedureFarm == null) {
            throw new CustomException("车间任务不存在");
        }

        // 2. 获取目标数量和已验收数量
        String targetNum = StrUtil.isEmpty(machinProcedureFarm.getTargetNum())
            ? CommonNumConstants.NUM_ZERO.toString()
            : machinProcedureFarm.getTargetNum();

        String acceptNum = StrUtil.isEmpty(machinProcedureFarm.getAcceptNum())
            ? CommonNumConstants.NUM_ZERO.toString()
            : machinProcedureFarm.getAcceptNum();

        // 3. 计算待验收数量 = 目标数量 - 已验收数量
        String pendingAcceptNum = CalculationUtil.subtract(targetNum, acceptNum, ErpConstants.NUM_AFTER_DOT, RoundingMode.UP);

        // 如果计算结果小于0，则返回0
        if (CalculationUtil.compareTo(pendingAcceptNum, CommonNumConstants.NUM_ZERO.toString(), ErpConstants.NUM_AFTER_DOT, RoundingMode.UP) < 0) {
            pendingAcceptNum = CommonNumConstants.NUM_ZERO.toString();
        }

        // 4. 返回结果
        Map<String, Object> result = new HashMap<>();
        result.put("pendingAcceptNum", pendingAcceptNum);
        result.put("targetNum", targetNum);
        result.put("acceptNum", acceptNum);

        outputObject.setBean(result);
    }

    @Override
    public Map<String, Long> countPendingTaskByFarmIds(List<String> farmIds) {
        if (CollectionUtil.isEmpty(farmIds)) {
            return Collections.emptyMap();
        }
        List<String> states = Arrays.asList(
            MachinProcedureFarmState.WAIT_RECEIVE.getKey(),
            MachinProcedureFarmState.WAIT_EXECUTED.getKey()
        );
        QueryWrapper<MachinProcedureFarm> qw = new QueryWrapper<>();
        qw.select("farm_id", "COUNT(1) as cnt");
        qw.in(MybatisPlusUtil.toColumns(MachinProcedureFarm::getFarmId), farmIds);
        qw.in(MybatisPlusUtil.toColumns(MachinProcedureFarm::getState), states);
        qw.groupBy(MybatisPlusUtil.toColumns(MachinProcedureFarm::getFarmId));
        List<Map<String, Object>> rows = baseMapper.selectMaps(qw);
        Map<String, Long> result = new HashMap<>();
        for (String farmId : farmIds) {
            result.put(farmId, 0L);
        }
        for (Map<String, Object> row : rows) {
            Object farmId = row.get("farm_id");
            Object cnt = row.get("cnt");
            if (farmId != null && cnt != null) {
                result.put(farmId.toString(), ((Number) cnt).longValue());
            }
        }
        return result;
    }

    @Override
    public Map<String, String> sumPendingTargetNumByFarmIds(List<String> farmIds) {
        if (CollectionUtil.isEmpty(farmIds)) {
            return Collections.emptyMap();
        }
        List<String> states = Arrays.asList(
            MachinProcedureFarmState.WAIT_RECEIVE.getKey(),
            MachinProcedureFarmState.WAIT_EXECUTED.getKey()
        );
        QueryWrapper<MachinProcedureFarm> qw = new QueryWrapper<>();
        qw.select(MybatisPlusUtil.toColumns(MachinProcedureFarm::getFarmId), MybatisPlusUtil.toColumns(MachinProcedureFarm::getTargetNum));
        qw.in(MybatisPlusUtil.toColumns(MachinProcedureFarm::getFarmId), farmIds);
        qw.in(MybatisPlusUtil.toColumns(MachinProcedureFarm::getState), states);
        List<MachinProcedureFarm> list = baseMapper.selectList(qw);
        Map<String, String> result = new HashMap<>();
        for (String farmId : farmIds) {
            result.put(farmId, CommonNumConstants.NUM_ZERO.toString());
        }
        for (MachinProcedureFarm item : list) {
            String farmId = item.getFarmId();
            if (StrUtil.isEmpty(farmId)) {
                continue;
            }
            String targetNum = StrUtil.isEmpty(item.getTargetNum()) ? CommonNumConstants.NUM_ZERO.toString() : item.getTargetNum();
            String sum = result.getOrDefault(farmId, CommonNumConstants.NUM_ZERO.toString());
            result.put(farmId, CalculationUtil.add(sum, targetNum, ErpConstants.NUM_AFTER_DOT, RoundingMode.UP));
        }
        return result;
    }

    @Override
    public void queryGanttListByMonth(InputObject inputObject, OutputObject outputObject) {
        Map<String, Object> params = inputObject.getParams();
        String yearMonth = params.get("yearMonth").toString();
        String type = params.get("type").toString();
        String objectId = params.get("objectId").toString();
        YearMonth ym;
        try {
            ym = YearMonth.parse(yearMonth, DateTimeFormatter.ofPattern("yyyy-MM"));
        } catch (Exception e) {
            throw new CustomException("yearMonth格式错误，应为 yyyy-MM");
        }
        String monthStartStr = ym.atDay(1).format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + " 00:00:00";
        String monthEndStr = ym.atEndOfMonth().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + " 23:59:59";

        // 1. 不管有没有任务，都加载车间列表（按范围）
        List<Farm> farmList;
        if (StrUtil.equals(type, "farm") && StrUtil.isNotEmpty(objectId)) {
            farmList = farmService.queryFarmListByIds(Collections.singletonList(objectId));
        } else if (StrUtil.equals(type, "department")) {
            String departmentId = InputObject.getLogParamsStatic().get("departmentId").toString();
            List<String> farmIdList = farmService.queryFarmIdListByDepartmentId(departmentId);
            farmList = CollectionUtil.isEmpty(farmIdList) ? Collections.emptyList() : farmService.queryFarmListByIds(farmIdList);
        } else {
            farmList = farmService.queryEnabledFarmList();
        }
        List<Map<String, Object>> farmsData = farmList.stream()
            .map(f -> {
                Map<String, Object> m = new HashMap<>();
                m.put("id", f.getId());
                m.put("name", f.getName());
                return m;
            })
            .collect(Collectors.toList());

        // 2. 按「工序可执行车间」反推：每个车间只加载该车间可执行的工序（工序-设备-车间）
        QueryWrapper<WorkProcedure> wpQw = new QueryWrapper<>();
        wpQw.eq(MybatisPlusUtil.toColumns(WorkProcedure::getDeleteFlag), DeleteFlagEnum.NOT_DELETE.getKey());
        List<WorkProcedure> allProcedureList = workProcedureService.list(wpQw);
        List<String> allProcedureIds = allProcedureList.stream().map(WorkProcedure::getId).filter(StrUtil::isNotEmpty).distinct().collect(Collectors.toList());
        Map<String, List<Farm>> procedureIdToFarms = CollectionUtil.isEmpty(allProcedureIds)
            ? Collections.emptyMap()
            : workProcedureService.queryExecuteFarmByWorkProcedureIds(allProcedureIds);
        Map<String, List<Map<String, Object>>> proceduresPerFarm = new HashMap<>();
        for (Farm farm : farmList) {
            String farmId = farm.getId();
            List<Map<String, Object>> proceduresData = allProcedureList.stream()
                .filter(p -> {
                    List<Farm> farms = procedureIdToFarms.get(p.getId());
                    return farms != null && farms.stream().anyMatch(f -> farmId.equals(f.getId()));
                })
                .map(p -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", p.getId());
                    m.put("name", p.getName());
                    return m;
                })
                .collect(Collectors.toList());
            proceduresPerFarm.put(farmId, proceduresData);
        }

        // 3. 按月份查询车间任务（可能为空）
        List<MachinProcedureFarm> list;
        if (StrUtil.equals(type, "farm") && StrUtil.isEmpty(objectId)) {
            list = Collections.emptyList();
        } else if (StrUtil.equals(type, "department") && CollectionUtil.isEmpty(farmList)) {
            list = Collections.emptyList();
        } else {
            QueryWrapper<MachinProcedureFarm> qw = new QueryWrapper<>();
            qw.isNotNull(MybatisPlusUtil.toColumns(MachinProcedureFarm::getPlanStartTime));
            qw.le(MybatisPlusUtil.toColumns(MachinProcedureFarm::getPlanStartTime), monthEndStr);
            qw.and(w -> w.isNull(MybatisPlusUtil.toColumns(MachinProcedureFarm::getPlanEndTime))
                .or().ge(MybatisPlusUtil.toColumns(MachinProcedureFarm::getPlanEndTime), monthStartStr));
            if (StrUtil.equals(type, "farm") && StrUtil.isNotEmpty(objectId)) {
                qw.eq(MybatisPlusUtil.toColumns(MachinProcedureFarm::getFarmId), objectId);
            } else if (StrUtil.equals(type, "department") && CollectionUtil.isNotEmpty(farmList)) {
                List<String> farmIds = farmList.stream().map(Farm::getId).collect(Collectors.toList());
                qw.in(MybatisPlusUtil.toColumns(MachinProcedureFarm::getFarmId), farmIds);
            }
            list = list(qw);
        }
        List<Map<String, Object>> rowsData = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(list)) {
            farmService.setDataMation(list, MachinProcedureFarm::getFarmId);
            machinProcedureService.setDataMation(list, MachinProcedureFarm::getMachinProcedureId);
            machinService.setDataMation(list, MachinProcedureFarm::getMachinId);
            List<MachinProcedure> procList = list.stream()
                .map(MachinProcedureFarm::getMachinProcedureMation)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
            if (CollectionUtil.isNotEmpty(procList)) {
                workProcedureService.setDataMation(procList, MachinProcedure::getProcedureId);
            }
            for (MachinProcedureFarm farm : list) {
                Map<String, Object> bean = BeanUtil.beanToMap(farm);
                if (farm.getFarmMation() != null) {
                    bean.put("farmMation", BeanUtil.beanToMap(farm.getFarmMation()));
                }
                if (farm.getMachinMation() != null) {
                    bean.put("machinMation", BeanUtil.beanToMap(farm.getMachinMation()));
                }
                if (farm.getMachinProcedureMation() != null) {
                    bean.put("machinProcedureMation", BeanUtil.beanToMap(farm.getMachinProcedureMation()));
                    String procedureName = farm.getMachinProcedureMation().getProcedureMation() != null
                        ? farm.getMachinProcedureMation().getProcedureMation().getName() : StrUtil.EMPTY;
                    bean.put("procedureName", procedureName);
                } else {
                    bean.put("procedureName", StrUtil.EMPTY);
                }
                rowsData.add(bean);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("farms", farmsData);
        result.put("proceduresPerFarm", proceduresPerFarm);
        result.put("rows", rowsData);
        outputObject.setBean(result);
        outputObject.settotal(rowsData.size());
    }

}
