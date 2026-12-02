package com.skyeye.performance.assessment.service;

import com.skyeye.base.business.service.SkyeyeBusinessService;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.performance.assessment.entity.PerfAssessment;
import com.skyeye.performance.assessment.entity.PerfAssessmentDetail;
import com.skyeye.performance.cycle.entity.PerfCycle;

import java.util.List;

public interface PerfAssessmentService extends SkyeyeBusinessService<PerfAssessment> {

    int generateByCycle(PerfCycle cycle, String userId);

    void queryPerformanceDashboard(InputObject inputObject, OutputObject outputObject);

    long countByCycleId(String cycleId);

    long countBySchemeId(String schemeId);

    void fillAutoScores(InputObject inputObject, OutputObject outputObject);

    /**
     * 我的考核：当前登录员工作为被考核人的考核单列表。
     */
    void queryMyAssessmentList(InputObject inputObject, OutputObject outputObject);

    /**
     * 360汇总后只更新明细得分与考核单总分/等级，不走完整 write 链路。
     */
    void saveAfter360Aggregate(String assessmentId, List<PerfAssessmentDetail> details);

    /**
     * 按周期清空考核单：仅删除非「审核中 / 审核通过」的单据。
     */
    void clearByCycle(InputObject inputObject, OutputObject outputObject);
}
