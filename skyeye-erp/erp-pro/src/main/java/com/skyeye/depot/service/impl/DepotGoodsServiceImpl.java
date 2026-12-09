package com.skyeye.depot.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.github.yulichang.toolkit.JoinWrappers;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.skyeye.annotation.service.SkyeyeService;
import com.skyeye.annotation.tenant.IgnoreTenant;
import com.skyeye.base.business.service.impl.SkyeyeBusinessServiceImpl;
import com.skyeye.common.constans.CommonConstants;
import com.skyeye.common.constans.CommonNumConstants;
import com.skyeye.common.object.OutputObject;
import com.skyeye.common.tenant.context.TenantContext;
import com.skyeye.common.util.mybatisplus.MybatisPlusUtil;
import com.skyeye.depot.dao.DepotGoodsDao;
import com.skyeye.depot.entity.DepotGoods;
import com.skyeye.depot.service.DepotGoodsService;
import com.skyeye.material.entity.Material;
import com.skyeye.material.entity.MaterialNorms;
import com.skyeye.material.service.MaterialNormsService;
import com.skyeye.material.service.MaterialService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 仓库存放明细与本仓库安全库存。
 * 查询统一先 fillMation，再 fillDefaultSafety（明细未写安全库存时回落商品规格）。
 */
@Service
@SkyeyeService(name = "仓库存放的商品规格", groupName = "仓库模块", manageShow = false)
public class DepotGoodsServiceImpl extends SkyeyeBusinessServiceImpl<DepotGoodsDao, DepotGoods> implements DepotGoodsService {

    @Autowired
    @Lazy
    private MaterialService materialService;

    @Autowired
    @Lazy
    private MaterialNormsService materialNormsService;

    /**
     * 按规格对比这个仓库已有明细：去掉的删除，新选的新增，还在的更新（含安全库存）。
     * 同一仓库同一规格只留一行，对比键是 normsId。
     */
    @Override
    @Transactional(value = TRANSACTION_MANAGER_VALUE, rollbackFor = Exception.class)
    public void saveBatchList(List<DepotGoods> goodsList, String userId, String depotId) {
        List<DepotGoods> newList = goodsList == null ? new ArrayList<>() : goodsList;
        QueryWrapper<DepotGoods> wrapper = new QueryWrapper<>();
        wrapper.eq(MybatisPlusUtil.toColumns(DepotGoods::getDepotId), depotId);
        List<DepotGoods> oldList = list(wrapper);
        Map<String, String> normsIdToId = oldList.stream()
            .filter(item -> StrUtil.isNotBlank(item.getNormsId()))
            .collect(Collectors.toMap(DepotGoods::getNormsId, DepotGoods::getId, (left, right) -> left));
        List<String> oldKeys = oldList.stream().map(DepotGoods::getNormsId).collect(Collectors.toList());
        List<String> newKeys = newList.stream().map(DepotGoods::getNormsId).filter(StrUtil::isNotBlank).distinct().collect(Collectors.toList());

        // (旧数据 - 新数据) 从数据库删除
        List<DepotGoods> deleteBeans = oldList.stream().filter(item -> !newKeys.contains(item.getNormsId())).collect(Collectors.toList());
        if (!CollectionUtils.isEmpty(deleteBeans)) {
            deleteById(deleteBeans.stream().map(DepotGoods::getId).collect(Collectors.toList()));
        }

        // (新数据 - 旧数据) 添加到数据库。清空主键，避免把前端带来的旧 id 写进去
        List<DepotGoods> addBeans = newList.stream()
            .filter(item -> item != null && StrUtil.isNotBlank(item.getNormsId()) && StrUtil.isNotBlank(item.getMaterialId()))
            .filter(item -> !oldKeys.contains(item.getNormsId()))
            .collect(Collectors.toList());
        if (!CollectionUtils.isEmpty(addBeans)) {
            Map<String, DepotGoods> distinct = addBeans.stream()
                .collect(Collectors.toMap(DepotGoods::getNormsId, item -> {
                    item.setId(null);
                    item.setDepotId(depotId);
                    if (StrUtil.isBlank(item.getSafetyTock())) {
                        item.setSafetyTock(CommonNumConstants.NUM_ZERO.toString());
                    }
                    return item;
                }, (left, right) -> left));
            createEntity(new ArrayList<>(distinct.values()), userId);
        }

        // 新旧都有的规格沿用原主键更新
        List<DepotGoods> editBeans = newList.stream()
            .filter(item -> item != null && oldKeys.contains(item.getNormsId()))
            .collect(Collectors.toList());
        if (!CollectionUtils.isEmpty(editBeans)) {
            editBeans.forEach(bean -> {
                bean.setId(normsIdToId.get(bean.getNormsId()));
                bean.setDepotId(depotId);
            });
            updateEntity(editBeans, userId);
        }
    }

    @Override
    public List<DepotGoods> queryByDepotId(String depotId) {
        QueryWrapper<DepotGoods> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(MybatisPlusUtil.toColumns(DepotGoods::getDepotId), depotId);
        List<DepotGoods> goodsList = list(queryWrapper);
        materialService.setDataMation(goodsList, DepotGoods::getMaterialId);
        materialNormsService.setDataMation(goodsList, DepotGoods::getNormsId);
        return goodsList;
    }

    /**
     * 指定规格列表：先按商品 groupBy 分页，再查本页商品在本仓库下的全部规格行。
     * IgnoreTenant + join 上显式租户条件，避免 PageHelper count 包一层后租户插件套错字段。
     */
    @Override
    @IgnoreTenant
    public void queryPageByDepotId(String depotId, Integer page, Integer limit, OutputObject outputObject) {
        // 第一页：只取本页 materialId（total=商品数）
        Page pages = PageHelper.startPage(page, limit);
        MPJLambdaWrapper<DepotGoods> materialWrapper = depotGoodsJoin(depotId)
            .select(DepotGoods::getMaterialId)
            .groupBy(DepotGoods::getMaterialId)
            .orderByAsc(DepotGoods::getMaterialId);
        List<DepotGoods> materialRows = skyeyeBaseMapper.selectJoinList(DepotGoods.class, materialWrapper);
        long total = pages.getTotal();
        if (CollectionUtil.isEmpty(materialRows)) {
            outputObject.setBeans(new ArrayList<>());
            outputObject.settotal(total);
            return;
        }
        List<String> materialIds = materialRows.stream()
            .map(DepotGoods::getMaterialId)
            .filter(StrUtil::isNotBlank)
            .collect(Collectors.toList());
        // 第二查不能再带 PageHelper，否则会再次分页截断规格
        PageHelper.clearPage();

        List<DepotGoods> goodsList = skyeyeBaseMapper.selectJoinList(DepotGoods.class,
            depotGoodsJoin(depotId)
                .selectAll(DepotGoods.class)
                .in(DepotGoods::getMaterialId, materialIds)
                .orderByAsc(DepotGoods::getMaterialId));
        fillMation(goodsList);
        fillDefaultSafety(goodsList);
        outputObject.setBeans(orderByMaterialIds(goodsList, materialIds));
        outputObject.settotal(total);
    }

    /**
     * 全部商品列表：启用规格按商品分页，再转成 DepotGoods 结构给前端复用同一张表。
     * 安全库存：明细已有值优先，否则 fillDefaultSafety 用商品规格。
     */
    @Override
    @IgnoreTenant
    public void queryEnabledNormsPage(String depotId, Integer page, Integer limit, OutputObject outputObject) {
        List<MaterialNorms> normsList = materialNormsService.queryEnabledNormsByMaterialPage(page, limit, outputObject);
        if (CollectionUtil.isEmpty(normsList)) {
            outputObject.setBeans(new ArrayList<>());
            return;
        }
        // 本仓库已单独配置过的安全库存（可能来自「全部商品」下的覆盖行）
        Map<String, String> depotSafetyMap = querySafetyTockMap(depotId);
        List<DepotGoods> rows = new ArrayList<>();
        for (MaterialNorms norms : normsList) {
            if (norms == null || StrUtil.isBlank(norms.getId())) {
                continue;
            }
            DepotGoods row = new DepotGoods();
            row.setDepotId(depotId);
            row.setMaterialId(norms.getMaterialId());
            row.setNormsId(norms.getId());
            row.setSafetyTock(depotSafetyMap.get(norms.getId()));
            rows.add(row);
        }
        fillMation(rows);
        fillDefaultSafety(rows);
        outputObject.setBeans(rows);
    }

    @Override
    @Transactional(value = TRANSACTION_MANAGER_VALUE, rollbackFor = Exception.class)
    public void deleteByDepotId(String depotId) {
        List<DepotGoods> goodsList = queryByDepotId(depotId);
        if (CollectionUtil.isEmpty(goodsList)) {
            return;
        }
        deleteById(goodsList.stream().map(DepotGoods::getId).collect(Collectors.toList()));
    }

    @Override
    @Transactional(value = TRANSACTION_MANAGER_VALUE, rollbackFor = Exception.class)
    public void deleteByNormsIds(String depotId, List<String> normsIds) {
        if (StrUtil.isBlank(depotId) || CollectionUtil.isEmpty(normsIds)) {
            return;
        }
        QueryWrapper<DepotGoods> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(MybatisPlusUtil.toColumns(DepotGoods::getDepotId), depotId);
        queryWrapper.in(MybatisPlusUtil.toColumns(DepotGoods::getNormsId), normsIds);
        List<DepotGoods> goodsList = list(queryWrapper);
        if (CollectionUtil.isEmpty(goodsList)) {
            return;
        }
        deleteById(goodsList.stream().map(DepotGoods::getId).collect(Collectors.toList()));
    }

    /**
     * 增量加入：已存在的规格跳过，只插入新 normsId；写入时带上提交的安全库存。
     */
    @Override
    public void addGoods(String depotId, List<DepotGoods> goodsList, String userId) {
        if (StrUtil.isBlank(depotId) || CollectionUtil.isEmpty(goodsList)) {
            return;
        }
        Set<String> exists = queryNormsIds(depotId);
        List<DepotGoods> rows = new ArrayList<>();
        for (DepotGoods item : goodsList) {
            if (item == null || StrUtil.isBlank(item.getNormsId()) || StrUtil.isBlank(item.getMaterialId()) || exists.contains(item.getNormsId())) {
                continue;
            }
            item.setId(null);
            item.setDepotId(depotId);
            if (StrUtil.isBlank(item.getSafetyTock())) {
                item.setSafetyTock(CommonNumConstants.NUM_ZERO.toString());
            }
            exists.add(item.getNormsId());
            rows.add(item);
        }
        if (CollectionUtil.isNotEmpty(rows)) {
            createEntity(rows, userId);
        }
    }

    /**
     * 保存本仓库安全库存。
     * createIfAbsent=false：只更新已有明细（指定规格，名单由 add/delete 维护）；
     * createIfAbsent=true：没有明细也插入一行，仅作全部商品下的安全库存覆盖。
     */
    @Override
    @Transactional(value = TRANSACTION_MANAGER_VALUE, rollbackFor = Exception.class)
    public void saveSafetyTock(String depotId, List<DepotGoods> goodsList, String userId, boolean createIfAbsent) {
        if (StrUtil.isBlank(depotId) || CollectionUtil.isEmpty(goodsList)) {
            return;
        }
        QueryWrapper<DepotGoods> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(MybatisPlusUtil.toColumns(DepotGoods::getDepotId), depotId);
        List<DepotGoods> oldList = list(queryWrapper);
        Map<String, DepotGoods> oldMap = oldList.stream()
            .filter(item -> StrUtil.isNotBlank(item.getNormsId()))
            .collect(Collectors.toMap(DepotGoods::getNormsId, item -> item, (left, right) -> left));
        List<DepotGoods> updateList = new ArrayList<>();
        List<DepotGoods> createList = new ArrayList<>();
        for (DepotGoods item : goodsList) {
            if (item == null || StrUtil.isBlank(item.getNormsId()) || StrUtil.isBlank(item.getMaterialId())) {
                continue;
            }
            String safetyTock = StrUtil.isBlank(item.getSafetyTock()) ? CommonNumConstants.NUM_ZERO.toString() : item.getSafetyTock();
            DepotGoods old = oldMap.get(item.getNormsId());
            if (old != null) {
                old.setSafetyTock(safetyTock);
                old.setMaterialId(item.getMaterialId());
                old.setDepotId(depotId);
                updateList.add(old);
                continue;
            }
            if (!createIfAbsent) {
                continue;
            }
            DepotGoods row = new DepotGoods();
            row.setDepotId(depotId);
            row.setMaterialId(item.getMaterialId());
            row.setNormsId(item.getNormsId());
            row.setSafetyTock(safetyTock);
            createList.add(row);
        }
        if (CollectionUtil.isNotEmpty(updateList)) {
            updateEntity(updateList, userId);
        }
        if (CollectionUtil.isNotEmpty(createList)) {
            createEntity(createList, userId);
        }
    }

    @Override
    public Set<String> queryNormsIds(String depotId) {
        QueryWrapper<DepotGoods> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(MybatisPlusUtil.toColumns(DepotGoods::getDepotId), depotId);
        List<DepotGoods> goodsList = list(queryWrapper);
        if (CollectionUtil.isEmpty(goodsList)) {
            return CollectionUtil.newHashSet();
        }
        return goodsList.stream().map(DepotGoods::getNormsId).filter(StrUtil::isNotBlank).collect(Collectors.toSet());
    }

    /** 明细联商品；租户在 IgnoreTenant 场景下手工补条件。 */
    private MPJLambdaWrapper<DepotGoods> depotGoodsJoin(String depotId) {
        MPJLambdaWrapper<DepotGoods> wrapper = JoinWrappers.lambda("dg", DepotGoods.class)
            .innerJoin(Material.class, "ma", Material::getId, DepotGoods::getMaterialId)
            .eq(DepotGoods::getDepotId, depotId);
        if (tenantEnable) {
            String tenantId = TenantContext.getTenantId();
            wrapper.eq("dg." + CommonConstants.TENANT_ID_FIELD, tenantId);
            wrapper.eq("ma." + CommonConstants.TENANT_ID_FIELD, tenantId);
        }
        return wrapper;
    }

    private void fillMation(List<DepotGoods> goodsList) {
        materialService.setDataMation(goodsList, DepotGoods::getMaterialId);
        materialNormsService.setDataMation(goodsList, DepotGoods::getNormsId);
    }

    /**
     * 回显用：库里 safety_tock 为空时，用 normsMation.safetyTock（商品默认）填到行上，不写回库。
     */
    private void fillDefaultSafety(List<DepotGoods> goodsList) {
        if (CollectionUtil.isEmpty(goodsList)) {
            return;
        }
        for (DepotGoods item : goodsList) {
            if (item == null || StrUtil.isNotBlank(item.getSafetyTock())) {
                continue;
            }
            MaterialNorms norms = item.getNormsMation();
            item.setSafetyTock(norms != null && StrUtil.isNotBlank(norms.getSafetyTock())
                ? norms.getSafetyTock() : CommonNumConstants.NUM_ZERO.toString());
        }
    }

    /** 本仓库已落库的安全库存，供全部商品列表覆盖默认值。 */
    private Map<String, String> querySafetyTockMap(String depotId) {
        if (StrUtil.isBlank(depotId)) {
            return new LinkedHashMap<>();
        }
        QueryWrapper<DepotGoods> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(MybatisPlusUtil.toColumns(DepotGoods::getDepotId), depotId);
        List<DepotGoods> goodsList = list(queryWrapper);
        if (CollectionUtil.isEmpty(goodsList)) {
            return new LinkedHashMap<>();
        }
        return goodsList.stream()
            .filter(item -> StrUtil.isNotBlank(item.getNormsId()) && StrUtil.isNotBlank(item.getSafetyTock()))
            .collect(Collectors.toMap(DepotGoods::getNormsId, DepotGoods::getSafetyTock, (left, right) -> left, LinkedHashMap::new));
    }

    /** 规格行顺序与本页商品分页顺序一致，方便前端按商品合并。 */
    private List<DepotGoods> orderByMaterialIds(List<DepotGoods> goodsList, List<String> materialIds) {
        Map<String, List<DepotGoods>> goodsMap = goodsList.stream()
            .collect(Collectors.groupingBy(DepotGoods::getMaterialId, LinkedHashMap::new, Collectors.toList()));
        List<DepotGoods> ordered = new ArrayList<>();
        for (String materialId : materialIds) {
            ordered.addAll(goodsMap.getOrDefault(materialId, new ArrayList<>()));
        }
        return ordered;
    }
}
