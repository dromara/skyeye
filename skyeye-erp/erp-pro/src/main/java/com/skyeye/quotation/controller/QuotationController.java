package com.skyeye.quotation.controller;

import com.skyeye.annotation.api.Api;
import com.skyeye.annotation.api.ApiImplicitParam;
import com.skyeye.annotation.api.ApiImplicitParams;
import com.skyeye.annotation.api.ApiOperation;
import com.skyeye.common.entity.features.SubmitSkyeyeFlowable;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.quotation.entity.Quotation;
import com.skyeye.quotation.service.QuotationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Api(value = "销售报价单", tags = "销售报价单", modelName = "销售模块")
public class QuotationController {

    @Autowired
    private QuotationService quotationService;

    @ApiOperation(id = "queryQuotationToList", value = "分页查询销售报价单", method = "POST", allUse = "2")
    @ApiImplicitParams(classBean = CommonPageInfo.class)
    @RequestMapping("/post/QuotationController/queryQuotationToList")
    public void queryQuotationToList(InputObject inputObject, OutputObject outputObject) {
        quotationService.queryPageList(inputObject, outputObject);
    }

    @ApiOperation(id = "queryQuotationById", value = "销售报价单详情", method = "GET", allUse = "2")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "id", name = "id", value = "主键id", required = "required")})
    @RequestMapping("/post/QuotationController/queryQuotationById")
    public void queryQuotationById(InputObject inputObject, OutputObject outputObject) {
        quotationService.selectById(inputObject, outputObject);
    }

    @ApiOperation(id = "writeQuotation", value = "新增/编辑销售报价单", method = "POST", allUse = "1")
    @ApiImplicitParams(classBean = Quotation.class)
    @RequestMapping("/post/QuotationController/writeQuotation")
    public void writeQuotation(InputObject inputObject, OutputObject outputObject) {
        quotationService.saveOrUpdateEntity(inputObject, outputObject);
    }

    @ApiOperation(id = "deleteQuotation", value = "删除销售报价单", method = "DELETE", allUse = "1")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "id", name = "id", value = "主键id", required = "required")})
    @RequestMapping("/post/QuotationController/deleteQuotation")
    public void deleteQuotation(InputObject inputObject, OutputObject outputObject) {
        quotationService.deleteById(inputObject, outputObject);
    }

    @ApiOperation(id = "submitQuotation", value = "销售报价单提交审批", method = "PUT", allUse = "1")
    @ApiImplicitParams(classBean = SubmitSkyeyeFlowable.class)
    @RequestMapping("/post/QuotationController/submitQuotation")
    public void submitQuotation(InputObject inputObject, OutputObject outputObject) {
        quotationService.submitToApproval(inputObject, outputObject);
    }

    @ApiOperation(id = "revokeQuotation", value = "撤销销售报价单审批", method = "PUT", allUse = "1")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "processInstanceId", name = "processInstanceId", value = "流程实例id", required = "required")})
    @RequestMapping("/post/QuotationController/revokeQuotation")
    public void revokeQuotation(InputObject inputObject, OutputObject outputObject) {
        quotationService.revoke(inputObject, outputObject);
    }

    @ApiOperation(id = "invalidQuotation", value = "失效销售报价单", method = "POST", allUse = "1")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "id", name = "id", value = "主键id", required = "required")})
    @RequestMapping("/post/QuotationController/invalidQuotation")
    public void invalidQuotation(InputObject inputObject, OutputObject outputObject) {
        quotationService.invalidQuotation(inputObject, outputObject);
    }

    @ApiOperation(id = "insertQuotationToSalesOrder", value = "报价单转销售订单", method = "POST", allUse = "1")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "id", name = "id", value = "报价单id", required = "required")})
    @RequestMapping("/post/QuotationController/insertQuotationToSalesOrder")
    public void insertQuotationToSalesOrder(InputObject inputObject, OutputObject outputObject) {
        quotationService.insertQuotationToSalesOrder(inputObject, outputObject);
    }
}
