package com.skyeye.performance.assessment.service;

import com.skyeye.base.business.service.SkyeyeBusinessService;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.performance.assessment.entity.PerfAssessment;
import com.skyeye.performance.assessment.entity.PerfAssessmentRater;
import com.skyeye.performance.scheme.entity.PerfScheme;

import java.util.List;
import java.util.Map;

public interface PerfAssessmentRaterService extends SkyeyeBusinessService<PerfAssessmentRater> {

    List<PerfAssessmentRater> queryByAssessmentId(String assessmentId);

    void deleteByAssessmentId(String assessmentId);

    void initRatersForAssessment(PerfAssessment assessment, PerfScheme scheme);

    void initRatersForAssessment(PerfAssessment assessment, PerfScheme scheme, Map<String, Object> staffInfo);

    /**
     * 校验必填打分人（非「考核单可选」）能否解析出用户。
     * 无法解析时返回原因文案；可解析返回 null。
     */
    String checkRequiredRaters(PerfScheme scheme, Map<String, Object> staffInfo);

    void queryRaters(InputObject inputObject, OutputObject outputObject);

    /**
     * 待我评价：当前登录人作为评价人的考核单分页列表。
     */
    void queryMyPendingList(InputObject inputObject, OutputObject outputObject);

    /**
     * 待我评价详情：仅当当前登录人是该单评价人时返回考核单与本人评价记录。
     */
    void queryMyAssessmentForRate(InputObject inputObject, OutputObject outputObject);

    void saveRaterScores(InputObject inputObject, OutputObject outputObject);

    void aggregateRaterScores(InputObject inputObject, OutputObject outputObject);

    void deleteRaterById(String id);

    /**
     * 按考核单提交的评价人列表同步：有id的保留，无id的批量新增，未出现的批量删除。未传列表时不处理。
     */
    void saveRaters(String userId, PerfAssessment assessment);
}
