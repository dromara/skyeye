package com.skyeye.supplier.controller;

import com.skyeye.annotation.api.Api;
import com.skyeye.annotation.api.ApiImplicitParam;
import com.skyeye.annotation.api.ApiImplicitParams;
import com.skyeye.annotation.api.ApiOperation;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.supplier.entity.SupplierScorePeriod;
import com.skyeye.supplier.service.SupplierScorePeriodService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Api(value = "供应商评分期间", tags = "供应商评分期间", modelName = "采购模块")
public class SupplierScorePeriodController {

    @Autowired
    private SupplierScorePeriodService supplierScorePeriodService;

    @ApiOperation(id = "querySupplierScorePeriodList", value = "分页查询评分期间", method = "POST", allUse = "2")
    @ApiImplicitParams(classBean = CommonPageInfo.class)
    @RequestMapping("/post/SupplierScorePeriodController/querySupplierScorePeriodList")
    public void querySupplierScorePeriodList(InputObject inputObject, OutputObject outputObject) {
        supplierScorePeriodService.queryPageList(inputObject, outputObject);
    }

    @ApiOperation(id = "queryEnabledSupplierScorePeriodList", value = "已启用评分期间列表", method = "POST", allUse = "2")
    @RequestMapping("/post/SupplierScorePeriodController/queryEnabledSupplierScorePeriodList")
    public void queryEnabledSupplierScorePeriodList(InputObject inputObject, OutputObject outputObject) {
        supplierScorePeriodService.queryEnabledPeriodList(inputObject, outputObject);
    }

    @ApiOperation(id = "querySupplierScorePeriodById", value = "评分期间详情", method = "GET", allUse = "2")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "id", name = "id", value = "主键id", required = "required")})
    @RequestMapping("/post/SupplierScorePeriodController/querySupplierScorePeriodById")
    public void querySupplierScorePeriodById(InputObject inputObject, OutputObject outputObject) {
        supplierScorePeriodService.selectById(inputObject, outputObject);
    }

    @ApiOperation(id = "writeSupplierScorePeriod", value = "新增/编辑评分期间", method = "POST", allUse = "2")
    @ApiImplicitParams(classBean = SupplierScorePeriod.class)
    @RequestMapping("/post/SupplierScorePeriodController/writeSupplierScorePeriod")
    public void writeSupplierScorePeriod(InputObject inputObject, OutputObject outputObject) {
        supplierScorePeriodService.saveOrUpdateEntity(inputObject, outputObject);
    }

    @ApiOperation(id = "deleteSupplierScorePeriod", value = "删除评分期间", method = "DELETE", allUse = "2")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "id", name = "id", value = "主键id", required = "required")})
    @RequestMapping("/post/SupplierScorePeriodController/deleteSupplierScorePeriod")
    public void deleteSupplierScorePeriod(InputObject inputObject, OutputObject outputObject) {
        supplierScorePeriodService.deleteById(inputObject, outputObject);
    }

    @ApiOperation(id = "generateSupplierScorePeriodByYear", value = "按年份生成四个季度", method = "POST", allUse = "2")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "year", name = "year", value = "年份", required = "required")})
    @RequestMapping("/post/SupplierScorePeriodController/generateSupplierScorePeriodByYear")
    public void generateSupplierScorePeriodByYear(InputObject inputObject, OutputObject outputObject) {
        supplierScorePeriodService.generateYearPeriods(inputObject, outputObject);
    }
}
