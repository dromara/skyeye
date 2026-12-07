package com.skyeye.finance.credit.controller;

import com.skyeye.annotation.api.Api;
import com.skyeye.annotation.api.ApiImplicitParam;
import com.skyeye.annotation.api.ApiImplicitParams;
import com.skyeye.annotation.api.ApiOperation;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.finance.credit.entity.CustomerCredit;
import com.skyeye.finance.credit.service.CustomerCreditLogService;
import com.skyeye.finance.credit.service.CustomerCreditService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Api(value = "客户信用额度", tags = "客户信用额度", modelName = "财务中枢")
public class CustomerCreditController {

    @Autowired
    private CustomerCreditService customerCreditService;

    @Autowired
    private CustomerCreditLogService customerCreditLogService;

    @ApiOperation(id = "queryCustomerCreditList", value = "分页查询客户信用额度", method = "POST", allUse = "2")
    @ApiImplicitParams(classBean = CommonPageInfo.class)
    @RequestMapping("/post/CustomerCreditController/queryCustomerCreditList")
    public void queryCustomerCreditList(InputObject inputObject, OutputObject outputObject) {
        customerCreditService.queryPageList(inputObject, outputObject);
    }

    @ApiOperation(id = "queryCustomerCreditById", value = "客户信用额度详情", method = "GET", allUse = "2")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "id", name = "id", value = "主键id", required = "required")})
    @RequestMapping("/post/CustomerCreditController/queryCustomerCreditById")
    public void queryCustomerCreditById(InputObject inputObject, OutputObject outputObject) {
        customerCreditService.selectById(inputObject, outputObject);
    }

    @ApiOperation(id = "writeCustomerCredit", value = "新增/编辑客户信用额度", method = "POST", allUse = "1")
    @ApiImplicitParams(classBean = CustomerCredit.class)
    @RequestMapping("/post/CustomerCreditController/writeCustomerCredit")
    public void writeCustomerCredit(InputObject inputObject, OutputObject outputObject) {
        customerCreditService.saveOrUpdateEntity(inputObject, outputObject);
    }

    @ApiOperation(id = "queryCustomerCreditLogList", value = "客户信用额度变更历史", method = "POST", allUse = "2")
    @ApiImplicitParams(classBean = CommonPageInfo.class)
    @RequestMapping("/post/CustomerCreditController/queryCustomerCreditLogList")
    public void queryCustomerCreditLogList(InputObject inputObject, OutputObject outputObject) {
        customerCreditLogService.queryPageList(inputObject, outputObject);
    }
}
