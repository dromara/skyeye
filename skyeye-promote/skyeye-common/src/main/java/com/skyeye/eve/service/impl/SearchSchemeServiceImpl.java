/*******************************************************************************
 * Copyright 卫志强 QQ：598748873@qq.com Inc. All rights reserved. 开源地址：https://gitee.com/doc_wei01/skyeye
 ******************************************************************************/

package com.skyeye.eve.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONNull;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skyeye.annotation.service.SkyeyeService;
import com.skyeye.base.business.service.impl.SkyeyeBusinessServiceImpl;
import com.skyeye.common.enumeration.TenantEnum;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.common.tenant.context.TenantContext;
import com.skyeye.common.util.DataCommonUtil;
import com.skyeye.common.util.mybatisplus.MybatisPlusUtil;
import com.skyeye.eve.dao.SearchDao;
import com.skyeye.eve.dao.SearchSchemeDao;
import com.skyeye.eve.entity.search.SearchMation;
import com.skyeye.eve.entity.search.SearchScheme;
import com.skyeye.eve.service.SearchSchemeService;
import com.skyeye.exception.CustomException;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @ClassName: SearchSchemeServiceImpl
 * @Description: 用户高级筛选方案。保存键与高级搜索配置相同，都是 appId + 接口 urlId
 * @author: skyeye云系列--卫志强
 * @date: 2026/12/8
 * @Copyright: 2026 https://gitee.com/doc_wei01/skyeye Inc. All rights reserved.
 * 注意：本内容仅限购买后使用.禁止私自外泄以及用于其他的商业目的
 */
@Service
@SkyeyeService(name = "用户高级筛选方案", groupName = "系统公共模块", tenant = TenantEnum.NO_ISOLATION, allowDynamicAttrKey = false)
public class SearchSchemeServiceImpl extends SkyeyeBusinessServiceImpl<SearchSchemeDao, SearchScheme> implements SearchSchemeService {

    private static final int MAX_CONFIG_LENGTH = 200000;

    private static final int MAX_SCHEME_COUNT = 50;

    @Autowired
    private SearchSchemeDao searchSchemeDao;

    @Autowired
    private SearchDao searchDao;

    @Value("${skyeye.tenant.enable}")
    private boolean tenantEnable;

    @Override
    public void queryUserSearchScheme(InputObject inputObject, OutputObject outputObject) {
        Map<String, Object> params = inputObject.getParams();
        String urlId = params.get("urlId").toString();
        String pageKey = readPageKey(params);
        String appId = resolveAppId(readText(params, "appId"), urlId, false);
        outputObject.setBean(readScheme(getBaseUserId(inputObject), getTenantId(), appId, urlId, pageKey));
    }

    @Override
    @Transactional(value = TRANSACTION_MANAGER_VALUE, rollbackFor = Exception.class)
    public void saveUserSearchScheme(InputObject inputObject, OutputObject outputObject) {
        Map<String, Object> params = inputObject.getParams();
        String urlId = params.get("urlId").toString();
        String pageKey = readPageKey(params);
        String appId = resolveAppId(readText(params, "appId"), urlId, true);
        String paramsConfig = normalizeConfig(params.get("paramsConfig").toString());

        String userId = getBaseUserId(inputObject);
        String tenantId = getTenantId();
        SearchScheme existing = findScheme(userId, tenantId, appId, urlId, pageKey);
        if (existing == null) {
            SearchScheme scheme = new SearchScheme();
            DataCommonUtil.setId(scheme);
            scheme.setUserId(userId);
            scheme.setTenantId(tenantId);
            scheme.setAppId(appId);
            scheme.setUrlId(urlId);
            scheme.setPageKey(pageKey);
            scheme.setParamsConfig(paramsConfig);
            searchSchemeDao.insert(scheme);
            outputObject.setBean(scheme);
            return;
        }
        existing.setParamsConfig(paramsConfig);
        searchSchemeDao.updateById(existing);
        outputObject.setBean(existing);
    }

    private Map<String, Object> readScheme(String userId, String tenantId, String appId, String urlId, String pageKey) {
        Map<String, Object> result = new HashMap<>();
        result.put("schemes", new ArrayList<>());
        result.put("lastFilters", null);
        if (StrUtil.isBlank(appId)) {
            return result;
        }
        SearchScheme scheme = findScheme(userId, tenantId, appId, urlId, pageKey);
        if (scheme == null || StrUtil.isBlank(scheme.getParamsConfig())) {
            return result;
        }
        JSONObject json = JSONUtil.parseObj(scheme.getParamsConfig());
        JSONArray schemes = json.getJSONArray("schemes");
        result.put("schemes", schemes == null ? new ArrayList<>() : schemes);
        Object lastFilters = json.get("lastFilters");
        result.put("lastFilters", lastFilters == null || lastFilters instanceof JSONNull ? null : lastFilters);
        return result;
    }

    private SearchScheme findScheme(String userId, String tenantId, String appId, String urlId, String pageKey) {
        QueryWrapper<SearchScheme> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(MybatisPlusUtil.toColumns(SearchScheme::getUserId), userId);
        queryWrapper.eq(MybatisPlusUtil.toColumns(SearchScheme::getTenantId), tenantId);
        queryWrapper.eq(MybatisPlusUtil.toColumns(SearchScheme::getAppId), appId);
        queryWrapper.eq(MybatisPlusUtil.toColumns(SearchScheme::getUrlId), urlId);
        queryWrapper.eq(MybatisPlusUtil.toColumns(SearchScheme::getPageKey), pageKey);
        return searchSchemeDao.selectOne(queryWrapper);
    }

    /**
     * 前台没带 appId 时，用这条接口在高级搜索配置里的 appId。
     * 配置不存在时，查询返回空方案，保存则提示。
     */
    private String resolveAppId(String appId, String urlId, boolean required) {
        if (StrUtil.isNotBlank(appId)) {
            return appId;
        }
        QueryWrapper<SearchMation> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(MybatisPlusUtil.toColumns(SearchMation::getUrlId), urlId);
        List<SearchMation> configList = searchDao.selectList(queryWrapper);
        if (CollectionUtils.isEmpty(configList)) {
            if (required) {
                throw new CustomException("该接口没有高级搜索配置，无法保存筛选.");
            }
            return StrUtil.EMPTY;
        }
        if (configList.size() > 1) {
            throw new CustomException("该接口有多条高级搜索配置，无法确定所属服务.");
        }
        return configList.get(0).getAppId();
    }

    private String normalizeConfig(String paramsConfig) {
        if (StrUtil.isBlank(paramsConfig)) {
            throw new CustomException("筛选内容不能为空.");
        }
        if (paramsConfig.length() > MAX_CONFIG_LENGTH) {
            throw new CustomException("筛选内容过长.");
        }
        JSONObject json = JSONUtil.parseObj(paramsConfig);
        JSONArray schemes = json.getJSONArray("schemes");
        if (schemes != null && schemes.size() > MAX_SCHEME_COUNT) {
            throw new CustomException("保存的筛选不能超过50个.");
        }
        Object lastFilters = json.get("lastFilters");
        Map<String, Object> store = new HashMap<>();
        store.put("schemes", schemes == null ? new ArrayList<>() : schemes);
        store.put("lastFilters", lastFilters == null || lastFilters instanceof JSONNull ? null : lastFilters);
        return JSONUtil.toJsonStr(store);
    }

    private String readPageKey(Map<String, Object> params) {
        String pageKey = readText(params, "pageKey");
        if (pageKey.length() > 100) {
            throw new CustomException("页面标识过长.");
        }
        return pageKey;
    }

    private String readText(Map<String, Object> params, String key) {
        Object value = params.get(key);
        return value == null ? StrUtil.EMPTY : value.toString().trim();
    }

    private String getBaseUserId(InputObject inputObject) {
        Map<String, Object> user = inputObject.getLogParams();
        return user.get("id").toString();
    }

    private String getTenantId() {
        if (!tenantEnable) {
            return StrUtil.EMPTY;
        }
        return StrUtil.blankToDefault(TenantContext.getTenantId(), StrUtil.EMPTY);
    }

}
