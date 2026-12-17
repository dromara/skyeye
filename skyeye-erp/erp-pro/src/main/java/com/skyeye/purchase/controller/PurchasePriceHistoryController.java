package com.skyeye.purchase.controller;

import com.skyeye.annotation.api.Api;
import com.skyeye.annotation.api.ApiImplicitParams;
import com.skyeye.annotation.api.ApiOperation;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.purchase.service.PurchasePriceHistoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Api(value = "采购历史价", tags = "采购历史价", modelName = "采购模块")
public class PurchasePriceHistoryController {

    @Autowired
    private PurchasePriceHistoryService purchasePriceHistoryService;

    @ApiOperation(id = "queryPriceHistoryToList", value = "分页查询采购历史成交价", method = "POST", allUse = "2")
    @ApiImplicitParams(classBean = CommonPageInfo.class)
    @RequestMapping("/post/PurchasePriceHistoryController/queryPriceHistoryToList")
    public void queryPriceHistoryToList(InputObject inputObject, OutputObject outputObject) {
        purchasePriceHistoryService.queryPageList(inputObject, outputObject);
    }
}
