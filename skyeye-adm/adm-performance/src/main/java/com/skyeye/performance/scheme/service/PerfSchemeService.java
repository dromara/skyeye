package com.skyeye.performance.scheme.service;

import com.skyeye.base.business.service.SkyeyeBusinessService;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.performance.scheme.entity.PerfScheme;

import java.util.List;

public interface PerfSchemeService extends SkyeyeBusinessService<PerfScheme> {

    /**
     * 根据方案适用对象解析出员工id列表
     */
    List<String> resolveStaffIds(String schemeId);

    /**
     * 下拉选项：仅返回 id、name，可按关键字/启停筛选，不分页截断。
     */
    void queryListForSelect(InputObject inputObject, OutputObject outputObject);
}
