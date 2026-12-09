package com.skyeye.depot.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skyeye.annotation.service.SkyeyeService;
import com.skyeye.base.business.service.impl.SkyeyeBusinessServiceImpl;
import com.skyeye.common.constans.CommonNumConstants;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.common.util.mybatisplus.MybatisPlusUtil;
import com.skyeye.depot.classenum.DepotGoodsScopeType;
import com.skyeye.depot.dao.DepotGoodsScopeDao;
import com.skyeye.depot.entity.DepotGoods;
import com.skyeye.depot.entity.DepotGoodsScope;
import com.skyeye.depot.entity.DepotGoodsScopeSave;
import com.skyeye.depot.service.DepotGoodsScopeService;
import com.skyeye.depot.service.DepotGoodsService;
import com.skyeye.exception.CustomException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 一个仓库一行范围配置。
 * <p>
 * 指定规格：明细表存用户选中的规格，并带本仓库安全库存。
 * 全部商品：命中靠 scope_type=全部；明细不参与「是否存放」，只保留各规格的仓库安全库存覆盖。
 * 切到全部商品时不再清空明细，避免丢掉已设的仓库安全库存。
 */
@Service
@SkyeyeService(name = "仓库存放范围", groupName = "仓库模块", manageShow = false)
public class DepotGoodsScopeServiceImpl extends SkyeyeBusinessServiceImpl<DepotGoodsScopeDao, DepotGoodsScope> implements DepotGoodsScopeService {

    @Autowired
    private DepotGoodsService depotGoodsService;

    /**
     * 查询存放范围 + 当前页商品行。
     * bean=范围；rows=扁平规格（前端再按商品合并）。
     * customParamsMap.scopeType 有值时按预览范围查表，便于切换单选尚未保存时也能看列表。
     */
    @Override
    public void queryDepotGoodsScope(InputObject inputObject, OutputObject outputObject) {
        CommonPageInfo pageInfo = inputObject.getParams(CommonPageInfo.class);
        String depotId = pageInfo.getCustomParamsMapStr("depotId");
        if (StrUtil.isBlank(depotId)) {
            throw new CustomException("请选择仓库");
        }
        DepotGoodsScope scope = findScope(depotId);
        // 还没配过：页面按指定规格展示，不落库
        if (scope == null || StrUtil.isBlank(scope.getId())) {
            scope = new DepotGoodsScope();
            scope.setDepotId(depotId);
            scope.setScopeType(DepotGoodsScopeType.SPECIFIED.getKey());
        }
        scope.setGoodsList(new ArrayList<>());
        outputObject.setBean(scope);
        Integer requestScope = Convert.toInt(pageInfo.getCustomParamsMapStr("scopeType"), null);
        boolean all = requestScope == null
            ? DepotGoodsScopeType.ALL.getKey().equals(scope.getScopeType())
            : DepotGoodsScopeType.ALL.getKey().equals(requestScope);
        int page = pageInfo.getPage();
        int limit = pageInfo.getLimit();
        // 全部商品：启用规格分页 + 叠加本仓库安全库存；指定规格：只查明细表
        if (all) {
            depotGoodsService.queryEnabledNormsPage(depotId, page, limit, outputObject);
            return;
        }
        depotGoodsService.queryPageByDepotId(depotId, page, limit, outputObject);
    }

    /**
     * 保存范围行，明细增删与安全库存在 writePostpose 里做。
     * goodsList 同时承载「新增规格」和「安全库存」；removeNormsIds 只在指定规格下生效。
     */
    @Override
    @Transactional(value = TRANSACTION_MANAGER_VALUE, rollbackFor = Exception.class)
    public void saveDepotGoodsScope(InputObject inputObject, OutputObject outputObject) {
        DepotGoodsScopeSave save = inputObject.getParams(DepotGoodsScopeSave.class);
        String depotId = save.getDepotId();
        Integer scopeType = save.getScopeType();
        boolean all = DepotGoodsScopeType.ALL.getKey().equals(scopeType);
        boolean specified = DepotGoodsScopeType.SPECIFIED.getKey().equals(scopeType);
        if (!all && !specified) {
            throw new CustomException("请选择存放范围");
        }
        DepotGoodsScope scope = new DepotGoodsScope();
        DepotGoodsScope oldScope = findScope(depotId);
        // 同一仓库只更新这一行，不删了再插
        if (oldScope != null) {
            scope.setId(oldScope.getId());
        }
        List<DepotGoods> goodsList = CollectionUtil.isEmpty(save.getGoodsList()) ? new ArrayList<>() : save.getGoodsList();
        goodsList.forEach(goods -> {
            goods.setDepotId(depotId);
        });
        scope.setDepotId(depotId);
        scope.setScopeType(scopeType);
        scope.setGoodsList(goodsList);
        scope.setRemoveNormsIds(CollectionUtil.isEmpty(save.getRemoveNormsIds()) ? new ArrayList<>() : save.getRemoveNormsIds());
        // replaceGoods 历史标记；明细侧已改为增量，避免分页只提交当前页时误删其它页
        boolean wasSpecified = oldScope != null && DepotGoodsScopeType.SPECIFIED.getKey().equals(oldScope.getScopeType());
        scope.setReplaceGoods(!wasSpecified);
        saveOrUpdateEntity(scope, inputObject.getLogParams().get("id").toString());
        outputObject.setBean(selectById(scope.getId()));
        outputObject.settotal(CommonNumConstants.NUM_ONE);
    }

    /**
     * 范围行写完后处理明细：
     * 指定规格 = 移除 + 新增缺失行 + 更新已有行安全库存（不新建覆盖行）；
     * 全部商品 = 按提交 upsert 安全库存覆盖行（没有则插入）。
     */
    @Override
    protected void writePostpose(DepotGoodsScope entity, String userId) {
        super.writePostpose(entity, userId);
        if (DepotGoodsScopeType.SPECIFIED.getKey().equals(entity.getScopeType())) {
            depotGoodsService.deleteByNormsIds(entity.getDepotId(), entity.getRemoveNormsIds());
            depotGoodsService.addGoods(entity.getDepotId(), entity.getGoodsList(), userId);
            depotGoodsService.saveSafetyTock(entity.getDepotId(), entity.getGoodsList(), userId, false);
            return;
        }
        depotGoodsService.saveSafetyTock(entity.getDepotId(), entity.getGoodsList(), userId, true);
    }

    @Override
    public DepotGoodsScope getDataFromDb(String id) {
        DepotGoodsScope scope = super.getDataFromDb(id);
        scope.setGoodsList(new ArrayList<>());
        return scope;
    }

    @Override
    protected void deletePostpose(DepotGoodsScope entity) {
        if (entity != null && StrUtil.isNotBlank(entity.getDepotId())) {
            depotGoodsService.deleteByDepotId(entity.getDepotId());
        }
    }

    @Override
    public boolean isAllScope(String depotId) {
        DepotGoodsScope scope = findScope(depotId);
        return scope != null && DepotGoodsScopeType.ALL.getKey().equals(scope.getScopeType());
    }

    private DepotGoodsScope findScope(String depotId) {
        QueryWrapper<DepotGoodsScope> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(MybatisPlusUtil.toColumns(DepotGoodsScope::getDepotId), depotId);
        return getOne(queryWrapper, false);
    }
}
