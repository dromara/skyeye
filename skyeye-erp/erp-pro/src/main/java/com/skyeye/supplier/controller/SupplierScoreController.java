package com.skyeye.supplier.controller;

import com.skyeye.annotation.api.Api;
import com.skyeye.annotation.api.ApiImplicitParam;
import com.skyeye.annotation.api.ApiImplicitParams;
import com.skyeye.annotation.api.ApiOperation;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.supplier.entity.SupplierScore;
import com.skyeye.supplier.service.SupplierScoreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Api(value = "供应商评分", tags = "供应商评分", modelName = "采购模块")
public class SupplierScoreController {

    @Autowired
    private SupplierScoreService supplierScoreService;

    @ApiOperation(id = "querySupplierScoreToList", value = "分页查询供应商评分", method = "POST", allUse = "2")
    @ApiImplicitParams(classBean = CommonPageInfo.class)
    @RequestMapping("/post/SupplierScoreController/querySupplierScoreToList")
    public void querySupplierScoreToList(InputObject inputObject, OutputObject outputObject) {
        supplierScoreService.queryPageList(inputObject, outputObject);
    }

    @ApiOperation(id = "querySupplierScoreById", value = "供应商评分详情", method = "GET", allUse = "2")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "id", name = "id", value = "主键id", required = "required")})
    @RequestMapping("/post/SupplierScoreController/querySupplierScoreById")
    public void querySupplierScoreById(InputObject inputObject, OutputObject outputObject) {
        supplierScoreService.selectById(inputObject, outputObject);
    }

    @ApiOperation(id = "writeSupplierScore", value = "新增/编辑供应商评分", method = "POST", allUse = "2")
    @ApiImplicitParams(classBean = SupplierScore.class)
    @RequestMapping("/post/SupplierScoreController/writeSupplierScore")
    public void writeSupplierScore(InputObject inputObject, OutputObject outputObject) {
        supplierScoreService.saveOrUpdateEntity(inputObject, outputObject);
    }

    @ApiOperation(id = "deleteSupplierScore", value = "删除供应商评分", method = "DELETE", allUse = "2")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "id", name = "id", value = "主键id", required = "required")})
    @RequestMapping("/post/SupplierScoreController/deleteSupplierScore")
    public void deleteSupplierScore(InputObject inputObject, OutputObject outputObject) {
        supplierScoreService.deleteById(inputObject, outputObject);
    }
}
