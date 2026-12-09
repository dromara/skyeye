package com.skyeye.depot.service;

import com.skyeye.base.business.service.SkyeyeBusinessService;
import com.skyeye.common.object.OutputObject;
import com.skyeye.depot.entity.DepotGoods;

import java.util.List;
import java.util.Set;

public interface DepotGoodsService extends SkyeyeBusinessService<DepotGoods> {

    /**
     * 批量保存仓库存放的商品规格。按规格对比增删改。
     */
    void saveBatchList(List<DepotGoods> goodsList, String userId, String depotId);

    List<DepotGoods> queryByDepotId(String depotId);

    /**
     * 按仓库分页查已保存的规格，结果写入 outputObject 的 rows 和 total。
     */
    void queryPageByDepotId(String depotId, Integer page, Integer limit, OutputObject outputObject);

    /**
     * 分页查当前启用规格，供「全部商品」展示。结果写入 outputObject 的 rows 和 total。
     * 安全库存优先用本仓库已存值，没有则回落商品规格。
     */
    void queryEnabledNormsPage(String depotId, Integer page, Integer limit, OutputObject outputObject);

    void deleteByDepotId(String depotId);

    void deleteByNormsIds(String depotId, List<String> normsIds);

    /**
     * 只补还不存在的规格，不删原有明细。
     */
    void addGoods(String depotId, List<DepotGoods> goodsList, String userId);

    /**
     * 更新已存在明细的仓库安全库存；不存在时按需插入（全部商品下只存安全库存覆盖）。
     */
    void saveSafetyTock(String depotId, List<DepotGoods> goodsList, String userId, boolean createIfAbsent);

    Set<String> queryNormsIds(String depotId);
}
