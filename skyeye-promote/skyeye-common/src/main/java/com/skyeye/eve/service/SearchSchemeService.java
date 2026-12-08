/*******************************************************************************
 * Copyright 卫志强 QQ：598748873@qq.com Inc. All rights reserved. 开源地址：https://gitee.com/doc_wei01/skyeye
 ******************************************************************************/

package com.skyeye.eve.service;

import com.skyeye.base.business.service.SkyeyeBusinessService;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.eve.entity.search.SearchScheme;

/**
 * @ClassName: SearchSchemeService
 * @Description: 用户高级筛选方案服务接口层
 * @author: skyeye云系列--卫志强
 * @date: 2026/12/8
 * @Copyright: 2026 https://gitee.com/doc_wei01/skyeye Inc. All rights reserved.
 * 注意：本内容仅限购买后使用.禁止私自外泄以及用于其他的商业目的
 */
public interface SearchSchemeService extends SkyeyeBusinessService<SearchScheme> {

    void queryUserSearchScheme(InputObject inputObject, OutputObject outputObject);

    void saveUserSearchScheme(InputObject inputObject, OutputObject outputObject);

}
