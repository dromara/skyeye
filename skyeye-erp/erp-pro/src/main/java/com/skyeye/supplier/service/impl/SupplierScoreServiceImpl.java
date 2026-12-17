package com.skyeye.supplier.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skyeye.annotation.service.SkyeyeService;
import com.skyeye.base.business.service.impl.SkyeyeBusinessServiceImpl;
import com.skyeye.common.constans.CommonConstants;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.util.CalculationUtil;
import com.skyeye.common.util.mybatisplus.MybatisPlusUtil;
import com.skyeye.constants.ErpConstants;
import com.skyeye.exception.CustomException;
import com.skyeye.supplier.classenum.SupplierLevel;
import com.skyeye.supplier.dao.SupplierScoreDao;
import com.skyeye.supplier.entity.SupplierScore;
import com.skyeye.supplier.entity.SupplierScorePeriod;
import com.skyeye.supplier.service.SupplierScorePeriodService;
import com.skyeye.supplier.service.SupplierScoreService;
import com.skyeye.supplier.service.SupplierService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

@Service
@SkyeyeService(name = "供应商评分", groupName = "采购模块")
public class SupplierScoreServiceImpl extends SkyeyeBusinessServiceImpl<SupplierScoreDao, SupplierScore>
    implements SupplierScoreService {

    /** 一期固定权重：合格 / 准时 / 响应 / 价格 各 25% */
    private static final String WEIGHT = "0.25";

    @Autowired
    private SupplierService supplierService;

    @Autowired
    private SupplierScorePeriodService supplierScorePeriodService;

    @Override
    public QueryWrapper<SupplierScore> getQueryWrapper(CommonPageInfo commonPageInfo) {
        QueryWrapper<SupplierScore> wrapper = super.getQueryWrapper(commonPageInfo);
        String supplierId = StrUtil.blankToDefault(commonPageInfo.getHolderId(), commonPageInfo.getObjectId());
        if (StrUtil.isNotBlank(supplierId)) {
            wrapper.eq(MybatisPlusUtil.toColumns(SupplierScore::getSupplierId), supplierId);
        }
        String periodId = commonPageInfo.getCustomParamsMapStr("periodId");
        if (StrUtil.isNotBlank(periodId)) {
            wrapper.eq(MybatisPlusUtil.toColumns(SupplierScore::getPeriodId), periodId);
        } else {
            // 兼容旧筛选：按期间编码精确/模糊
            String period = commonPageInfo.getCustomParamsMapStr("period");
            if (StrUtil.isNotBlank(period)) {
                wrapper.eq(MybatisPlusUtil.toColumns(SupplierScore::getPeriod), period);
            } else if (StrUtil.isNotBlank(commonPageInfo.getKeyword())) {
                wrapper.like(MybatisPlusUtil.toColumns(SupplierScore::getPeriod), commonPageInfo.getKeyword());
            }
        }
        if (StrUtil.isNotBlank(commonPageInfo.getType())) {
            wrapper.eq(MybatisPlusUtil.toColumns(SupplierScore::getLevel), commonPageInfo.getType());
        }
        wrapper.orderByDesc(MybatisPlusUtil.toColumns(SupplierScore::getPeriod));
        return wrapper;
    }

    @Override
    public List<Map<String, Object>> queryPageDataList(InputObject inputObject) {
        List<Map<String, Object>> beans = super.queryPageDataList(inputObject);
        supplierService.setMationForMap(beans, "supplierId", "supplierMation");
        supplierScorePeriodService.setMationForMap(beans, "periodId", "periodMation");
        return beans;
    }

    @Override
    public SupplierScore selectById(String id) {
        SupplierScore score = super.selectById(id);
        if (score != null) {
            supplierService.setDataMation(score, SupplierScore::getSupplierId);
            supplierScorePeriodService.setDataMation(score, SupplierScore::getPeriodId);
        }
        return score;
    }

    @Override
    public void validatorEntity(SupplierScore entity) {
        if (StrUtil.isBlank(entity.getSupplierId())) {
            throw new CustomException("请选择供应商");
        }
        fillPeriod(entity);
        QueryWrapper<SupplierScore> wrapper = new QueryWrapper<>();
        wrapper.eq(MybatisPlusUtil.toColumns(SupplierScore::getSupplierId), entity.getSupplierId());
        wrapper.eq(MybatisPlusUtil.toColumns(SupplierScore::getPeriodId), entity.getPeriodId());
        if (StrUtil.isNotBlank(entity.getId())) {
            wrapper.ne(CommonConstants.ID, entity.getId());
        }
        if (count(wrapper) > 0) {
            throw new CustomException("该供应商在此评分期间已有评分记录");
        }
        fillScore(entity);
    }

    @Override
    public void createPrepose(SupplierScore entity) {
        fillPeriod(entity);
        fillScore(entity);
        if (StrUtil.isBlank(entity.getEvaluatorId())) {
            Map<String, Object> user = InputObject.getLogParamsStatic();
            if (user != null && user.get("id") != null) {
                entity.setEvaluatorId(user.get("id").toString());
            }
        }
    }

    @Override
    public void updatePrepose(SupplierScore entity) {
        fillPeriod(entity);
        fillScore(entity);
    }

    private void fillPeriod(SupplierScore entity) {
        if (StrUtil.isBlank(entity.getPeriodId())) {
            throw new CustomException("请选择评分期间");
        }
        SupplierScorePeriod period = supplierScorePeriodService.selectById(entity.getPeriodId());
        if (period == null || StrUtil.isBlank(period.getId())) {
            throw new CustomException("评分期间不存在或已删除");
        }
        entity.setPeriod(period.getPeriodCode());
        entity.setPeriodMation(period);
    }

    private void fillScore(SupplierScore entity) {
        String qualify = StrUtil.blankToDefault(entity.getQualifyRate(), "0");
        String onTime = StrUtil.blankToDefault(entity.getOnTimeRate(), "0");
        String response = String.valueOf(entity.getResponseScore() == null ? 0 : entity.getResponseScore());
        String price = String.valueOf(entity.getPriceScore() == null ? 0 : entity.getPriceScore());
        String total = CalculationUtil.add(
            CalculationUtil.multiply(qualify, WEIGHT, ErpConstants.NUM_AFTER_DOT),
            CalculationUtil.multiply(onTime, WEIGHT, ErpConstants.NUM_AFTER_DOT),
            ErpConstants.NUM_AFTER_DOT);
        total = CalculationUtil.add(total,
            CalculationUtil.multiply(response, WEIGHT, ErpConstants.NUM_AFTER_DOT),
            ErpConstants.NUM_AFTER_DOT);
        total = CalculationUtil.add(total,
            CalculationUtil.multiply(price, WEIGHT, ErpConstants.NUM_AFTER_DOT),
            ErpConstants.NUM_AFTER_DOT);
        entity.setTotalScore(total);
        entity.setLevel(calcLevel(total));
    }

    private Integer calcLevel(String totalScore) {
        if (CalculationUtil.compareTo(totalScore, "90", ErpConstants.NUM_AFTER_DOT, RoundingMode.UP) >= 0) {
            return SupplierLevel.LEVEL_A.getKey();
        }
        if (CalculationUtil.compareTo(totalScore, "75", ErpConstants.NUM_AFTER_DOT, RoundingMode.UP) >= 0) {
            return SupplierLevel.LEVEL_B.getKey();
        }
        if (CalculationUtil.compareTo(totalScore, "60", ErpConstants.NUM_AFTER_DOT, RoundingMode.UP) >= 0) {
            return SupplierLevel.LEVEL_C.getKey();
        }
        return SupplierLevel.LEVEL_D.getKey();
    }
}
