package com.skyeye.performance.assessment.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.github.yulichang.toolkit.JoinWrappers;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.skyeye.annotation.service.SkyeyeService;
import com.skyeye.annotation.tenant.IgnoreTenant;
import com.skyeye.base.business.service.impl.SkyeyeBusinessServiceImpl;
import com.skyeye.common.constans.CommonConstants;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.enumeration.FlowableStateEnum;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.common.tenant.context.TenantContext;
import com.skyeye.common.util.JsonConfigUtil;
import com.skyeye.common.util.mybatisplus.MybatisPlusUtil;
import com.skyeye.exception.CustomException;
import com.skyeye.performance.assessment.dao.PerfAssessmentDao;
import com.skyeye.performance.assessment.dao.PerfAssessmentRaterDao;
import com.skyeye.performance.assessment.entity.PerfAssessment;
import com.skyeye.performance.assessment.entity.PerfAssessmentDetail;
import com.skyeye.performance.assessment.entity.PerfAssessmentRater;
import com.skyeye.performance.assessment.entity.PerfAssessmentRaterScore;
import com.skyeye.performance.assessment.service.PerfAssessmentDetailService;
import com.skyeye.performance.assessment.service.PerfAssessmentRaterScoreService;
import com.skyeye.performance.assessment.service.PerfAssessmentRaterService;
import com.skyeye.performance.assessment.service.PerfAssessmentService;
import com.skyeye.performance.classenum.PerfDefaultRaterType;
import com.skyeye.performance.classenum.PerfSchemeType;
import com.skyeye.performance.cycle.entity.PerfCycle;
import com.skyeye.performance.cycle.service.PerfCycleService;
import com.skyeye.performance.scheme.entity.PerfScheme;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@SkyeyeService(name = "360评价人", groupName = "员工绩效", manageShow = false)
public class PerfAssessmentRaterServiceImpl
    extends SkyeyeBusinessServiceImpl<PerfAssessmentRaterDao, PerfAssessmentRater>
    implements PerfAssessmentRaterService {

    @Autowired
    private PerfAssessmentRaterScoreService perfAssessmentRaterScoreService;

    @Autowired
    private PerfAssessmentDetailService perfAssessmentDetailService;

    @Autowired
    @Lazy
    private PerfAssessmentService perfAssessmentService;

    @Autowired
    private PerfAssessmentDao perfAssessmentDao;

    @Autowired
    @Lazy
    private PerfCycleService perfCycleService;

    @Value("${skyeye.tenant.enable:false}")
    private Boolean tenantEnable;

    @Override
    public List<PerfAssessmentRater> queryByAssessmentId(String assessmentId) {
        QueryWrapper<PerfAssessmentRater> wrapper = new QueryWrapper<>();
        wrapper.eq(MybatisPlusUtil.toColumns(PerfAssessmentRater::getAssessmentId), assessmentId);
        List<PerfAssessmentRater> list = list(wrapper);
        if (CollectionUtil.isEmpty(list)) {
            return list;
        }
        List<String> userIds = list.stream().map(PerfAssessmentRater::getRaterUserId)
            .filter(StrUtil::isNotEmpty).distinct().collect(Collectors.toList());
        Map<String, Map<String, Object>> userMap = CollectionUtil.isEmpty(userIds)
            ? new HashMap<>() : iAuthUserService.queryUserNameList(userIds);
        List<PerfAssessmentRaterScore> allScores = perfAssessmentRaterScoreService.queryByAssessmentId(assessmentId);
        Map<String, List<PerfAssessmentRaterScore>> scoreMap = allScores.stream()
            .collect(Collectors.groupingBy(PerfAssessmentRaterScore::getRaterId));
        for (PerfAssessmentRater rater : list) {
            rater.setRaterUserMation(userMap.get(rater.getRaterUserId()));
            rater.setScoreList(scoreMap.getOrDefault(rater.getId(), new ArrayList<>()));
        }
        return list;
    }

    @Override
    public void deleteByAssessmentId(String assessmentId) {
        perfAssessmentRaterScoreService.deleteByAssessmentId(assessmentId);
        QueryWrapper<PerfAssessmentRater> wrapper = new QueryWrapper<>();
        wrapper.eq(MybatisPlusUtil.toColumns(PerfAssessmentRater::getAssessmentId), assessmentId);
        remove(wrapper);
    }

    @Override
    public void initRatersForAssessment(PerfAssessment assessment, PerfScheme scheme) {
        initRatersForAssessment(assessment, scheme, null);
    }

    @Override
    public void initRatersForAssessment(PerfAssessment assessment, PerfScheme scheme, Map<String, Object> staffInfo) {
        if (assessment == null || scheme == null) {
            return;
        }
        List<JSONObject> roles = resolveRoleConfigs(scheme);
        if (CollectionUtil.isEmpty(roles)) {
            return;
        }
        Map<String, Object> staff = staffInfo;
        if (staff == null) {
            Map<String, Map<String, Object>> staffMap =
                iAuthUserService.queryUserMationListByStaffIds(java.util.Arrays.asList(assessment.getObjectId()));
            staff = staffMap.getOrDefault(assessment.getObjectId(), new HashMap<>());
        }
        String err = checkRequiredRatersByRoles(roles, staff);
        if (StrUtil.isNotEmpty(err)) {
            String staffName = staff == null ? assessment.getObjectId()
                : StrUtil.blankToDefault(String.valueOf(staff.getOrDefault("name", assessment.getObjectId())),
                assessment.getObjectId());
            throw new CustomException(staffName + "：" + err);
        }
        String userId = StrUtil.EMPTY;
        for (JSONObject roleCfg : roles) {
            String role = roleCfg.getStr("role");
            BigDecimal weight = roleCfg.getBigDecimal("weight", BigDecimal.ZERO);
            if (StrUtil.isEmpty(role) || "1".equals(roleCfg.getStr("selectable"))) {
                continue;
            }
            List<String> raterUserIds = resolveDefaultUserIds(roleCfg, staff);
            for (String raterUserId : raterUserIds) {
                PerfAssessmentRater rater = new PerfAssessmentRater();
                rater.setAssessmentId(assessment.getId());
                rater.setRaterUserId(raterUserId);
                rater.setRaterRole(role);
                rater.setWeight(weight);
                rater.setState("draft");
                createEntity(rater, userId);
            }
        }
    }

    @Override
    public String checkRequiredRaters(PerfScheme scheme, Map<String, Object> staffInfo) {
        if (scheme == null) {
            return "考核方案不存在";
        }
        return checkRequiredRatersByRoles(resolveRoleConfigs(scheme), staffInfo);
    }

    private List<JSONObject> resolveRoleConfigs(PerfScheme scheme) {
        List<JSONObject> roles = JsonConfigUtil.parseObjList(scheme.getRaterRule());
        // KPI/OKR 未配置打分人时，默认直接上级（权重100%）
        if (CollectionUtil.isEmpty(roles)
            && !PerfSchemeType.DEGREE360.getKey().equals(scheme.getSchemeType())) {
            JSONObject def = new JSONObject();
            def.set("role", "上级");
            def.set("defaultType", PerfDefaultRaterType.LEADER.getKey());
            def.set("defaultUserId", "");
            def.set("fallbackUserId", "");
            def.set("selectable", 0);
            def.set("weight", 100);
            return Collections.singletonList(def);
        }
        return roles == null ? new ArrayList<>() : roles;
    }

    private String checkRequiredRatersByRoles(List<JSONObject> roles, Map<String, Object> staff) {
        if (CollectionUtil.isEmpty(roles)) {
            return null;
        }
        for (JSONObject roleCfg : roles) {
            String role = roleCfg.getStr("role");
            if (StrUtil.isEmpty(role) || "1".equals(roleCfg.getStr("selectable"))) {
                continue;
            }
            List<String> raterUserIds = resolveDefaultUserIds(roleCfg, staff);
            if (CollectionUtil.isEmpty(raterUserIds)) {
                String defaultType = roleCfg.getStr("defaultType");
                if (PerfDefaultRaterType.LEADER.getKey().equals(defaultType)) {
                    return "角色「" + role + "」无直接上级（或上级无账号），且未配置兜底人";
                }
                if (PerfDefaultRaterType.ASSESSED.getKey().equals(defaultType)) {
                    return "角色「" + role + "」被考核人无登录账号，且未配置兜底人";
                }
                if (PerfDefaultRaterType.USER.getKey().equals(defaultType)) {
                    return "角色「" + role + "」未配置指定用户";
                }
                return "角色「" + role + "」无法解析打分人";
            }
        }
        return null;
    }

    @Override
    public void queryRaters(InputObject inputObject, OutputObject outputObject) {
        String assessmentId = inputObject.getParams().get("assessmentId").toString();
        List<PerfAssessmentRater> list = queryByAssessmentId(assessmentId);
        outputObject.setBeans(list);
        outputObject.settotal(list.size());
    }

    @Override
    @IgnoreTenant
    public void queryMyPendingList(InputObject inputObject, OutputObject outputObject) {
        CommonPageInfo pageInfo = inputObject.getParams(CommonPageInfo.class);
        String userId = inputObject.getLogParams().get("id").toString();
        Page pages = PageHelper.startPage(pageInfo.getPage(), pageInfo.getLimit());
        // a=考核单，r=评价人；联表后分页，避免先查评价人再 IN
        MPJLambdaWrapper<PerfAssessment> wrapper = JoinWrappers.lambda("a", PerfAssessment.class)
            .selectAll(PerfAssessment.class)
            .selectAs(PerfAssessmentRater::getId, PerfAssessment::getMyRaterId)
            .selectAs(PerfAssessmentRater::getRaterRole, PerfAssessment::getMyRaterRole)
            .selectAs(PerfAssessmentRater::getState, PerfAssessment::getMyRaterState)
            .selectAs(PerfAssessmentRater::getWeight, PerfAssessment::getMyRaterWeight)
            // 防止联表后 r.id 覆盖考核单主键
            .selectAs(PerfAssessment::getId, PerfAssessment::getId)
            .innerJoin(PerfAssessmentRater.class, "r",
                PerfAssessmentRater::getAssessmentId, PerfAssessment::getId)
            .eq(PerfAssessmentRater::getRaterUserId, userId)
            .orderByDesc(PerfAssessment::getCreateTime);
        if (StrUtil.isNotEmpty(pageInfo.getState())) {
            wrapper.eq(PerfAssessmentRater::getState, pageInfo.getState());
        }
        if (StrUtil.isNotEmpty(pageInfo.getKeyword())) {
            String keyword = pageInfo.getKeyword();
            wrapper.and(w -> w.like(PerfAssessment::getName, keyword)
                .or().like(PerfAssessment::getOddNumber, keyword));
        }
        if (Boolean.TRUE.equals(tenantEnable)) {
            String tenantId = TenantContext.getTenantId();
            wrapper.eq("a." + CommonConstants.TENANT_ID_FIELD, tenantId);
            wrapper.eq("r." + CommonConstants.TENANT_ID_FIELD, tenantId);
        }
        List<PerfAssessment> assessments = perfAssessmentDao.selectJoinList(PerfAssessment.class, wrapper);
        if (CollectionUtil.isEmpty(assessments)) {
            outputObject.setBeans(new ArrayList<>());
            outputObject.settotal(pages.getTotal());
            return;
        }
        List<String> staffIds = assessments.stream().map(PerfAssessment::getObjectId)
            .filter(StrUtil::isNotEmpty).distinct().collect(Collectors.toList());
        Map<String, Map<String, Object>> staffMap = CollectionUtil.isEmpty(staffIds)
            ? new HashMap<>() : iAuthUserService.queryUserMationListByStaffIds(staffIds);
        List<String> cycleIds = assessments.stream().map(PerfAssessment::getCycleId)
            .filter(StrUtil::isNotEmpty).distinct().collect(Collectors.toList());
        Map<String, PerfCycle> cycleMap = CollectionUtil.isEmpty(cycleIds)
            ? new HashMap<>()
            : perfCycleService.selectByIds(cycleIds.toArray(new String[0])).stream()
            .collect(Collectors.toMap(PerfCycle::getId, item -> item, (a, b) -> a));
        assessments.forEach(item -> {
            item.setObjectMation(staffMap.get(item.getObjectId()));
            item.setCycleMation(cycleMap.get(item.getCycleId()));
        });
        outputObject.setBeans(assessments);
        outputObject.settotal(pages.getTotal());
    }

    @Override
    public void queryMyAssessmentForRate(InputObject inputObject, OutputObject outputObject) {
        String assessmentId = inputObject.getParams().get("assessmentId").toString();
        String userId = inputObject.getLogParams().get("id").toString();
        PerfAssessmentRater myRater = findMyRater(assessmentId, userId);
        if (myRater == null) {
            throw new CustomException("无权评价该考核单");
        }
        List<PerfAssessmentRaterScore> scores = perfAssessmentRaterScoreService.queryByRaterId(myRater.getId());
        myRater.setScoreList(scores == null ? new ArrayList<>() : scores);
        PerfAssessment assessment = perfAssessmentService.selectById(assessmentId);
        assessment.setRaterList(Collections.singletonList(myRater));
        outputObject.setBean(assessment);
    }

    @Override
    public void saveRaterScores(InputObject inputObject, OutputObject outputObject) {
        Map<String, Object> params = inputObject.getParams();
        String assessmentId = params.get("assessmentId").toString();
        String raterId = params.get("raterId").toString();
        Object scoreObj = params.get("scoreList");
        List<PerfAssessmentRaterScore> scoreList = JSONUtil.toList(JSONUtil.parseArray(JSONUtil.toJsonStr(scoreObj)),
            PerfAssessmentRaterScore.class);
        PerfAssessmentRater rater = selectById(raterId);
        if (rater == null || !assessmentId.equals(rater.getAssessmentId())) {
            throw new CustomException("评价人不存在");
        }
        String loginUserId = inputObject.getLogParams().get("id").toString();
        if (!StrUtil.equals(loginUserId, rater.getRaterUserId())) {
            throw new CustomException("只能为自己的评价打分");
        }
        PerfAssessment assessment = perfAssessmentService.selectById(assessmentId);
        if (assessment == null) {
            throw new CustomException("考核单不存在");
        }
        if (!FlowableStateEnum.DRAFT.getKey().equals(assessment.getState())
            && !FlowableStateEnum.REJECT.getKey().equals(assessment.getState())
            && !FlowableStateEnum.REVOKE.getKey().equals(assessment.getState())) {
            throw new CustomException("当前考核单状态不允许打分");
        }
        perfAssessmentRaterScoreService.saveScores(assessmentId, raterId, scoreList);
        rater.setState("done");
        updateById(rater);
        List<PerfAssessmentRater> list = queryByAssessmentId(assessmentId);
        // 全部评价人评完后自动汇总到明细（KPI 单人打分也适用，无需再点「汇总」）
        boolean allDone = CollectionUtil.isNotEmpty(list)
            && list.stream().allMatch(item -> "done".equals(item.getState()));
        if (allDone) {
            doAggregateToDetails(assessmentId);
            list = queryByAssessmentId(assessmentId);
        }
        outputObject.setBeans(list);
        outputObject.settotal(list.size());
    }

    @Override
    public void deleteRaterById(String id) {
        perfAssessmentRaterScoreService.deleteByRaterId(id);
        deleteById(id);
    }

    @Override
    public void saveRaters(String userId, PerfAssessment assessment) {
        if (assessment == null || assessment.getRaterList() == null) {
            return;
        }
        List<PerfAssessmentRater> submitList = assessment.getRaterList();
        java.util.Set<String> keepIds = submitList.stream()
            .map(PerfAssessmentRater::getId)
            .filter(StrUtil::isNotEmpty)
            .collect(Collectors.toSet());
        QueryWrapper<PerfAssessmentRater> oldWrapper = new QueryWrapper<>();
        oldWrapper.eq(MybatisPlusUtil.toColumns(PerfAssessmentRater::getAssessmentId), assessment.getId());
        List<PerfAssessmentRater> oldList = list(oldWrapper);
        List<String> removeIds = oldList.stream()
            .map(PerfAssessmentRater::getId)
            .filter(id -> StrUtil.isNotEmpty(id) && !keepIds.contains(id))
            .collect(Collectors.toList());
        if (CollectionUtil.isNotEmpty(removeIds)) {
            perfAssessmentRaterScoreService.deleteByRaterIds(removeIds);
            deleteById(removeIds);
        }

        List<PerfAssessmentRater> newItems = submitList.stream()
            .filter(item -> StrUtil.isEmpty(item.getId()))
            .collect(Collectors.toList());
        if (CollectionUtil.isEmpty(newItems)) {
            return;
        }
        PerfAssessment dbAssessment = perfAssessmentService.selectById(assessment.getId());
        if (dbAssessment == null || dbAssessment.getSchemeMation() == null) {
            throw new CustomException("考核方案不存在");
        }
        List<JSONObject> roles = JsonConfigUtil.parseObjList(dbAssessment.getSchemeMation().getRaterRule());
        java.util.Set<String> existKeys = oldList.stream()
            .filter(item -> !removeIds.contains(item.getId()))
            .map(item -> item.getRaterRole() + "#" + item.getRaterUserId())
            .collect(Collectors.toSet());
        List<PerfAssessmentRater> createList = new ArrayList<>();
        for (PerfAssessmentRater item : newItems) {
            JSONObject roleCfg = roles.stream()
                .filter(role -> StrUtil.equals(item.getRaterRole(), role.getStr("role")))
                .findFirst().orElse(null);
            if (roleCfg == null) {
                throw new CustomException("评价角色不存在");
            }
            if (!"1".equals(roleCfg.getStr("selectable"))) {
                throw new CustomException("角色「" + item.getRaterRole() + "」不能在考核单中选择");
            }
            List<String> allowedUserIds = resolveDefaultUserIds(roleCfg, dbAssessment.getObjectMation());
            if (CollectionUtil.isEmpty(allowedUserIds)) {
                throw new CustomException("角色「" + item.getRaterRole() + "」默认评价人没有登录账号，且未配置兜底人");
            }
            List<String> raterUserIds;
            if (PerfDefaultRaterType.USER.getKey().equals(roleCfg.getStr("defaultType"))) {
                if (StrUtil.isEmpty(item.getRaterUserId()) || !allowedUserIds.contains(item.getRaterUserId())) {
                    throw new CustomException("请从指定用户中选择评价人");
                }
                raterUserIds = java.util.Collections.singletonList(item.getRaterUserId());
            } else if (StrUtil.isNotEmpty(item.getRaterUserId())) {
                if (!allowedUserIds.contains(item.getRaterUserId())) {
                    throw new CustomException("评价人不在默认评价人范围内");
                }
                raterUserIds = java.util.Collections.singletonList(item.getRaterUserId());
            } else {
                raterUserIds = allowedUserIds;
            }
            BigDecimal weight = roleCfg.getBigDecimal("weight", BigDecimal.ZERO);
            for (String raterUserId : raterUserIds) {
                String key = item.getRaterRole() + "#" + raterUserId;
                if (existKeys.contains(key)) {
                    continue;
                }
                existKeys.add(key);
                PerfAssessmentRater one = new PerfAssessmentRater();
                one.setAssessmentId(assessment.getId());
                one.setRaterRole(item.getRaterRole());
                one.setRaterUserId(raterUserId);
                one.setWeight(weight);
                one.setState(StrUtil.blankToDefault(item.getState(), "draft"));
                createList.add(one);
            }
        }
        if (CollectionUtil.isNotEmpty(createList)) {
            createEntity(createList, userId);
        }
    }

    @Override
    public void aggregateRaterScores(InputObject inputObject, OutputObject outputObject) {
        String assessmentId = inputObject.getParams().get("id").toString();
        doAggregateToDetails(assessmentId);
    }

    /**
     * 按评价人权重汇总到考核明细，并回写总分/等级。
     */
    private void doAggregateToDetails(String assessmentId) {
        List<PerfAssessmentRater> raters = listRatersWithScores(assessmentId);
        if (CollectionUtil.isEmpty(raters)) {
            throw new CustomException("请先配置评价人");
        }
        List<PerfAssessmentDetail> details = perfAssessmentDetailService.queryByAssessmentId(assessmentId);
        if (CollectionUtil.isEmpty(details)) {
            throw new CustomException("考核明细为空");
        }
        // raterId -> (schemeItemId/itemName -> score)
        Map<String, Map<String, BigDecimal>> scoreByRater = new HashMap<>();
        for (PerfAssessmentRater rater : raters) {
            if (CollectionUtil.isEmpty(rater.getScoreList())) {
                continue;
            }
            Map<String, BigDecimal> scoreMap = new HashMap<>();
            for (PerfAssessmentRaterScore score : rater.getScoreList()) {
                if (score.getScore() == null) {
                    continue;
                }
                if (StrUtil.isNotEmpty(score.getSchemeItemId())) {
                    scoreMap.put(score.getSchemeItemId(), score.getScore());
                }
                if (StrUtil.isNotEmpty(score.getItemName())) {
                    scoreMap.put(score.getItemName(), score.getScore());
                }
            }
            scoreByRater.put(rater.getId(), scoreMap);
        }
        for (PerfAssessmentDetail detail : details) {
            BigDecimal weightedSum = BigDecimal.ZERO;
            BigDecimal weightSum = BigDecimal.ZERO;
            for (PerfAssessmentRater rater : raters) {
                if (rater.getWeight() == null || rater.getWeight().compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                Map<String, BigDecimal> scoreMap = scoreByRater.get(rater.getId());
                if (scoreMap == null || scoreMap.isEmpty()) {
                    continue;
                }
                BigDecimal score = null;
                if (StrUtil.isNotEmpty(detail.getSchemeItemId())) {
                    score = scoreMap.get(detail.getSchemeItemId());
                }
                if (score == null && StrUtil.isNotEmpty(detail.getName())) {
                    score = scoreMap.get(detail.getName());
                }
                if (score == null) {
                    continue;
                }
                weightedSum = weightedSum.add(score.multiply(rater.getWeight()));
                weightSum = weightSum.add(rater.getWeight());
            }
            if (weightSum.compareTo(BigDecimal.ZERO) > 0) {
                detail.setScore(weightedSum.divide(weightSum, 2, RoundingMode.HALF_UP));
                detail.setRemark(StrUtil.blankToDefault(detail.getRemark(), "评价加权汇总"));
            }
        }
        perfAssessmentService.saveAfter360Aggregate(assessmentId, details);
    }

    private PerfAssessmentRater findMyRater(String assessmentId, String userId) {
        if (StrUtil.isEmpty(assessmentId) || StrUtil.isEmpty(userId)) {
            return null;
        }
        QueryWrapper<PerfAssessmentRater> wrapper = new QueryWrapper<>();
        wrapper.eq(MybatisPlusUtil.toColumns(PerfAssessmentRater::getAssessmentId), assessmentId);
        wrapper.eq(MybatisPlusUtil.toColumns(PerfAssessmentRater::getRaterUserId), userId);
        wrapper.last("LIMIT 1");
        return getOne(wrapper, false);
    }

    private List<PerfAssessmentRater> listRatersWithScores(String assessmentId) {
        QueryWrapper<PerfAssessmentRater> wrapper = new QueryWrapper<>();
        wrapper.eq(MybatisPlusUtil.toColumns(PerfAssessmentRater::getAssessmentId), assessmentId);
        List<PerfAssessmentRater> list = list(wrapper);
        if (CollectionUtil.isEmpty(list)) {
            return list;
        }
        List<PerfAssessmentRaterScore> allScores = perfAssessmentRaterScoreService.queryByAssessmentId(assessmentId);
        Map<String, List<PerfAssessmentRaterScore>> scoreMap = allScores.stream()
            .collect(Collectors.groupingBy(PerfAssessmentRaterScore::getRaterId));
        for (PerfAssessmentRater rater : list) {
            rater.setScoreList(scoreMap.getOrDefault(rater.getId(), new ArrayList<>()));
        }
        return list;
    }

    /**
     * 按方案「默认打分人」解析用户 id；直接上级/被考核人解析不到时，使用角色上的 fallbackUserId 兜底。
     */
    private List<String> resolveDefaultUserIds(JSONObject roleCfg, Map<String, Object> staff) {
        String defaultType = roleCfg.getStr("defaultType");
        if (PerfDefaultRaterType.ASSESSED.getKey().equals(defaultType)) {
            String userId = userIdOfStaff(staff);
            if (StrUtil.isNotEmpty(userId)) {
                return java.util.Collections.singletonList(userId);
            }
            return parseUserIds(roleCfg.getStr("fallbackUserId"));
        }
        if (PerfDefaultRaterType.LEADER.getKey().equals(defaultType)) {
            Object leader = staff == null ? null : staff.get("leaderStaffId");
            if (leader != null && StrUtil.isNotEmpty(leader.toString())) {
                Map<String, Map<String, Object>> leaderMap =
                    iAuthUserService.queryUserMationListByStaffIds(java.util.Arrays.asList(leader.toString()));
                String userId = userIdOfStaff(leaderMap.get(leader.toString()));
                if (StrUtil.isNotEmpty(userId)) {
                    return java.util.Collections.singletonList(userId);
                }
            }
            return parseUserIds(roleCfg.getStr("fallbackUserId"));
        }
        if (PerfDefaultRaterType.USER.getKey().equals(defaultType)) {
            return parseUserIds(roleCfg.getStr("defaultUserId"));
        }
        return new ArrayList<>();
    }

    private List<String> parseUserIds(String raw) {
        if (StrUtil.isEmpty(raw) || !raw.trim().startsWith("[")) {
            return new ArrayList<>();
        }
        return JSONUtil.toList(raw, String.class).stream().filter(StrUtil::isNotEmpty).collect(Collectors.toList());
    }

    private String userIdOfStaff(Map<String, Object> staff) {
        if (staff == null || staff.get("userId") == null) {
            return null;
        }
        String userId = staff.get("userId").toString();
        return StrUtil.isEmpty(userId) ? null : userId;
    }
}
