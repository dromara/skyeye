package com.skyeye.depot.controller;

import com.skyeye.annotation.api.Api;
import com.skyeye.annotation.api.ApiImplicitParams;
import com.skyeye.annotation.api.ApiOperation;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.depot.entity.DepotGoodsScopeSave;
import com.skyeye.depot.service.DepotGoodsScopeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Api(value = "仓库存放商品", tags = "仓库存放商品", modelName = "仓库模块")
public class DepotGoodsController {

    @Autowired
    private DepotGoodsScopeService depotGoodsScopeService;

    @ApiOperation(id = "queryDepotGoodsScope", value = "查询仓库存放的商品规格", method = "POST", allUse = "2")
    @ApiImplicitParams(classBean = CommonPageInfo.class)
    @RequestMapping("/post/DepotGoodsController/queryDepotGoodsScope")
    public void queryDepotGoodsScope(InputObject inputObject, OutputObject outputObject) {
        depotGoodsScopeService.queryDepotGoodsScope(inputObject, outputObject);
    }

    @ApiOperation(id = "saveDepotGoodsScope", value = "保存仓库存放的商品规格", method = "POST", allUse = "2")
    @ApiImplicitParams(classBean = DepotGoodsScopeSave.class)
    @RequestMapping("/post/DepotGoodsController/saveDepotGoodsScope")
    public void saveDepotGoodsScope(InputObject inputObject, OutputObject outputObject) {
        depotGoodsScopeService.saveDepotGoodsScope(inputObject, outputObject);
    }
}
