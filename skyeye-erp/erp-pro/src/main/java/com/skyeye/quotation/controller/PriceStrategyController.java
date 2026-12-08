package com.skyeye.quotation.controller;

import com.skyeye.annotation.api.Api;
import com.skyeye.annotation.api.ApiImplicitParam;
import com.skyeye.annotation.api.ApiImplicitParams;
import com.skyeye.annotation.api.ApiOperation;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.quotation.entity.PriceStrategy;
import com.skyeye.quotation.entity.SuggestPriceQuery;
import com.skyeye.quotation.service.PriceStrategyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Api(value = "价格策略", tags = "价格策略", modelName = "销售模块")
public class PriceStrategyController {

    @Autowired
    private PriceStrategyService priceStrategyService;

    @ApiOperation(id = "queryStrategyToList", value = "分页查询价格策略", method = "POST", allUse = "2")
    @ApiImplicitParams(classBean = CommonPageInfo.class)
    @RequestMapping("/post/PriceStrategyController/queryStrategyToList")
    public void queryStrategyToList(InputObject inputObject, OutputObject outputObject) {
        priceStrategyService.queryPageList(inputObject, outputObject);
    }

    @ApiOperation(id = "queryStrategyById", value = "价格策略详情", method = "GET", allUse = "2")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "id", name = "id", value = "主键id", required = "required")})
    @RequestMapping("/post/PriceStrategyController/queryStrategyById")
    public void queryStrategyById(InputObject inputObject, OutputObject outputObject) {
        priceStrategyService.selectById(inputObject, outputObject);
    }

    @ApiOperation(id = "writePriceStrategy", value = "新增/编辑价格策略", method = "POST", allUse = "1")
    @ApiImplicitParams(classBean = PriceStrategy.class)
    @RequestMapping("/post/PriceStrategyController/writePriceStrategy")
    public void writePriceStrategy(InputObject inputObject, OutputObject outputObject) {
        priceStrategyService.saveOrUpdateEntity(inputObject, outputObject);
    }

    @ApiOperation(id = "deletePriceStrategy", value = "删除价格策略", method = "DELETE", allUse = "1")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "id", name = "id", value = "主键id", required = "required")})
    @RequestMapping("/post/PriceStrategyController/deletePriceStrategy")
    public void deletePriceStrategy(InputObject inputObject, OutputObject outputObject) {
        priceStrategyService.deleteById(inputObject, outputObject);
    }

    @ApiOperation(id = "calcSuggestPrice", value = "计算建议单价", method = "POST", allUse = "2")
    @ApiImplicitParams(classBean = SuggestPriceQuery.class)
    @RequestMapping("/post/PriceStrategyController/calcSuggestPrice")
    public void calcSuggestPrice(InputObject inputObject, OutputObject outputObject) {
        priceStrategyService.calcSuggestPrice(inputObject, outputObject);
    }
}
