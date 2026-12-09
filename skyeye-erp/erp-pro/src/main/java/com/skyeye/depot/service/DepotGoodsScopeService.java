package com.skyeye.depot.service;

import com.skyeye.base.business.service.SkyeyeBusinessService;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.depot.entity.DepotGoodsScope;

public interface DepotGoodsScopeService extends SkyeyeBusinessService<DepotGoodsScope> {

    void queryDepotGoodsScope(InputObject inputObject, OutputObject outputObject);

    void saveDepotGoodsScope(InputObject inputObject, OutputObject outputObject);

    /**
     * 是否配置为全部商品。这种仓库的「仅看当前仓库」等于全部启用规格。
     */
    boolean isAllScope(String depotId);
}
