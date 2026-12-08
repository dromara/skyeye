/*******************************************************************************
 * Copyright 卫志强 QQ：598748873@qq.com Inc. All rights reserved. 开源地址：https://gitee.com/doc_wei01/skyeye
 ******************************************************************************/

package com.skyeye.eve.controller;

import com.skyeye.annotation.api.Api;
import com.skyeye.annotation.api.ApiImplicitParam;
import com.skyeye.annotation.api.ApiImplicitParams;
import com.skyeye.annotation.api.ApiOperation;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.eve.entity.search.SearchMation;
import com.skyeye.eve.service.SearchConfigService;
import com.skyeye.eve.service.SearchSchemeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @ClassName: SearchConfigController
 * @Description: 高级查询配置管理类
 * @author: skyeye云系列--卫志强
 * @date: 2022/7/16 16:41
 * @Copyright: 2022 https://gitee.com/doc_wei01/skyeye Inc. All rights reserved.
 * 注意：本内容仅限购买后使用.禁止私自外泄以及用于其他的商业目的
 */
@RestController
@Api(value = "高级查询配置", tags = "高级查询配置", modelName = "系统公共模块")
public class SearchConfigController {

    @Autowired
    private SearchConfigService searchConfigService;

    @Autowired
    private SearchSchemeService searchSchemeService;

    @ApiOperation(id = "querySearchParamsConfigToHtml", value = "根据urlId以及appId获取高级查询的参数配置信息----用于前台使用", method = "POST", allUse = "0")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "urlId", name = "urlId", value = "接口的urlId", required = "required"),
        @ApiImplicitParam(id = "appId", name = "appId", value = "微服务的APPID", required = "required")})
    @RequestMapping("/post/SearchConfigController/querySearchParamsConfigToHtml")
    public void querySearchParamsConfigToHtml(InputObject inputObject, OutputObject outputObject) {
        searchConfigService.querySearchParamsConfigToHtml(inputObject, outputObject);
    }

    @ApiOperation(id = "querySearchParamsConfig", value = "根据urlId以及appId获取高级查询的参数配置信息----用于后台使用", method = "POST", allUse = "0")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "urlId", name = "urlId", value = "接口的urlId", required = "required"),
        @ApiImplicitParam(id = "appId", name = "appId", value = "微服务的APPID", required = "required")})
    @RequestMapping("/post/SearchConfigController/querySearchParamsConfig")
    public void querySearchParamsConfig(InputObject inputObject, OutputObject outputObject) {
        searchConfigService.querySearchParamsConfig(inputObject, outputObject);
    }

    @ApiOperation(id = "queryUserSearchScheme", value = "获取当前用户在指定接口上保存的筛选方案", method = "POST", allUse = "2")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "urlId", name = "urlId", value = "接口的urlId", required = "required"),
        @ApiImplicitParam(id = "appId", name = "appId", value = "微服务的APPID，不传时按该接口的高级搜索配置确定"),
        @ApiImplicitParam(id = "pageKey", name = "pageKey", value = "同一接口多张表时的区分键")})
    @RequestMapping("/post/SearchConfigController/queryUserSearchScheme")
    public void queryUserSearchScheme(InputObject inputObject, OutputObject outputObject) {
        searchSchemeService.queryUserSearchScheme(inputObject, outputObject);
    }

    @ApiOperation(id = "saveUserSearchScheme", value = "保存当前用户在指定接口上的筛选方案", method = "POST", allUse = "2")
    @ApiImplicitParams({
        @ApiImplicitParam(id = "urlId", name = "urlId", value = "接口的urlId", required = "required"),
        @ApiImplicitParam(id = "appId", name = "appId", value = "微服务的APPID，不传时按该接口的高级搜索配置确定"),
        @ApiImplicitParam(id = "pageKey", name = "pageKey", value = "同一接口多张表时的区分键"),
        @ApiImplicitParam(id = "paramsConfig", name = "paramsConfig", value = "筛选方案JSON", required = "required")})
    @RequestMapping("/post/SearchConfigController/saveUserSearchScheme")
    public void saveUserSearchScheme(InputObject inputObject, OutputObject outputObject) {
        searchSchemeService.saveUserSearchScheme(inputObject, outputObject);
    }

    @ApiOperation(id = "writeSearchConfigMation", value = "新增/编辑高级查询配置", method = "POST", allUse = "1")
    @ApiImplicitParams(classBean = SearchMation.class)
    @RequestMapping("/post/SearchConfigController/writeSearchConfigMation")
    public void writeSearchConfigMation(InputObject inputObject, OutputObject outputObject) {
        searchConfigService.writeSearchConfigMation(inputObject, outputObject);
    }

}
