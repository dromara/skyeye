package com.skyeye.supplier.service;

import com.skyeye.base.business.service.SkyeyeBusinessService;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.supplier.entity.SupplierScorePeriod;

public interface SupplierScorePeriodService extends SkyeyeBusinessService<SupplierScorePeriod> {

    /** 已启用期间列表，供评分表单/筛选下拉 */
    void queryEnabledPeriodList(InputObject inputObject, OutputObject outputObject);

    /** 按年份一次性生成四个季度（已存在的跳过） */
    void generateYearPeriods(InputObject inputObject, OutputObject outputObject);
}
