package com.skyeye.material.controller;

import com.skyeye.annotation.api.Api;
import com.skyeye.annotation.api.ApiImplicitParams;
import com.skyeye.annotation.api.ApiOperation;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.material.service.StockBalanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Api(value = "库存余额", tags = "库存余额", modelName = "商品模块")
public class StockBalanceController {

    @Autowired
    private StockBalanceService stockBalanceService;

    @ApiOperation(id = "queryBalanceToList", value = "分页查询库存余额", method = "POST", allUse = "2")
    @ApiImplicitParams(classBean = CommonPageInfo.class)
    @RequestMapping("/post/StockBalanceController/queryBalanceToList")
    public void queryBalanceToList(InputObject inputObject, OutputObject outputObject) {
        stockBalanceService.queryBalanceToList(inputObject, outputObject);
    }
}
