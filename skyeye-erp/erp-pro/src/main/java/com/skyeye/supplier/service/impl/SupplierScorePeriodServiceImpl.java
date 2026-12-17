package com.skyeye.supplier.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skyeye.annotation.service.SkyeyeService;
import com.skyeye.base.business.service.impl.SkyeyeBusinessServiceImpl;
import com.skyeye.common.constans.CommonConstants;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.enumeration.EnableEnum;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.common.util.mybatisplus.MybatisPlusUtil;
import com.skyeye.exception.CustomException;
import com.skyeye.supplier.classenum.SupplierScoreQuarter;
import com.skyeye.supplier.dao.SupplierScorePeriodDao;
import com.skyeye.supplier.entity.SupplierScorePeriod;
import com.skyeye.supplier.service.SupplierScorePeriodService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@SkyeyeService(name = "供应商评分期间", groupName = "采购模块")
public class SupplierScorePeriodServiceImpl extends SkyeyeBusinessServiceImpl<SupplierScorePeriodDao, SupplierScorePeriod>
    implements SupplierScorePeriodService {

    @Override
    public QueryWrapper<SupplierScorePeriod> getQueryWrapper(CommonPageInfo commonPageInfo) {
        QueryWrapper<SupplierScorePeriod> wrapper = super.getQueryWrapper(commonPageInfo);
        if (commonPageInfo.getEnabled() != null) {
            wrapper.eq(MybatisPlusUtil.toColumns(SupplierScorePeriod::getEnabled), commonPageInfo.getEnabled());
        }
        if (StrUtil.isNotBlank(commonPageInfo.getKeyword())) {
            wrapper.and(w -> w.like(MybatisPlusUtil.toColumns(SupplierScorePeriod::getName), commonPageInfo.getKeyword())
                .or().like(MybatisPlusUtil.toColumns(SupplierScorePeriod::getPeriodCode), commonPageInfo.getKeyword())
                .or().like(MybatisPlusUtil.toColumns(SupplierScorePeriod::getYear), commonPageInfo.getKeyword()));
        }
        wrapper.orderByDesc(MybatisPlusUtil.toColumns(SupplierScorePeriod::getPeriodCode));
        return wrapper;
    }

    @Override
    public void validatorEntity(SupplierScorePeriod entity) {
        fillPeriodFields(entity);
        QueryWrapper<SupplierScorePeriod> wrapper = new QueryWrapper<>();
        wrapper.eq(MybatisPlusUtil.toColumns(SupplierScorePeriod::getPeriodCode), entity.getPeriodCode());
        if (StrUtil.isNotBlank(entity.getId())) {
            wrapper.ne(CommonConstants.ID, entity.getId());
        }
        if (count(wrapper) > 0) {
            throw new CustomException("期间编码已存在：" + entity.getPeriodCode());
        }
    }

    @Override
    public void createPrepose(SupplierScorePeriod entity) {
        fillPeriodFields(entity);
    }

    @Override
    public void updatePrepose(SupplierScorePeriod entity) {
        fillPeriodFields(entity);
    }

    @Override
    public void queryEnabledPeriodList(InputObject inputObject, OutputObject outputObject) {
        QueryWrapper<SupplierScorePeriod> wrapper = new QueryWrapper<>();
        wrapper.eq(MybatisPlusUtil.toColumns(SupplierScorePeriod::getEnabled), EnableEnum.ENABLE_USING.getKey());
        wrapper.orderByDesc(MybatisPlusUtil.toColumns(SupplierScorePeriod::getPeriodCode));
        List<SupplierScorePeriod> list = list(wrapper);
        outputObject.setBeans(list);
        outputObject.settotal(list.size());
    }

    @Override
    public void generateYearPeriods(InputObject inputObject, OutputObject outputObject) {
        Map<String, Object> params = inputObject.getParams();
        String year = params.get("year") == null ? StrUtil.EMPTY : params.get("year").toString().trim();
        if (StrUtil.isBlank(year) || !year.matches("\\d{4}")) {
            throw new CustomException("请选择正确的年份");
        }
        QueryWrapper<SupplierScorePeriod> existWrapper = new QueryWrapper<>();
        existWrapper.eq(MybatisPlusUtil.toColumns(SupplierScorePeriod::getYear), year);
        Map<String, SupplierScorePeriod> existMap = list(existWrapper).stream()
            .collect(Collectors.toMap(SupplierScorePeriod::getPeriodCode, item -> item, (a, b) -> a, LinkedHashMap::new));

        String userId = InputObject.getLogParamsStatic().get("id").toString();
        List<SupplierScorePeriod> createList = new ArrayList<>();
        for (SupplierScoreQuarter quarter : SupplierScoreQuarter.values()) {
            String code = quarter.buildPeriodCode(year);
            if (existMap.containsKey(code)) {
                continue;
            }
            SupplierScorePeriod period = new SupplierScorePeriod();
            period.setYear(year);
            period.setQuarter(quarter.getKey());
            period.setPeriodCode(code);
            period.setName(quarter.buildPeriodName(year));
            period.setStartDate(quarter.buildStartDate(year));
            period.setEndDate(quarter.buildEndDate(year));
            period.setEnabled(EnableEnum.ENABLE_USING.getKey());
            createList.add(period);
        }
        if (!createList.isEmpty()) {
            createEntity(createList, userId);
        }
        outputObject.setBean(createList);
        outputObject.settotal(createList.size());
    }

    private void fillPeriodFields(SupplierScorePeriod entity) {
        if (StrUtil.isBlank(entity.getYear()) || StrUtil.isBlank(entity.getQuarter())) {
            throw new CustomException("请选择年份和季度");
        }
        SupplierScoreQuarter quarter = SupplierScoreQuarter.getByKey(entity.getQuarter());
        if (quarter == null) {
            throw new CustomException("季度只能是 Q1～Q4");
        }
        entity.setQuarter(quarter.getKey());
        entity.setPeriodCode(quarter.buildPeriodCode(entity.getYear()));
        if (StrUtil.isBlank(entity.getName())) {
            entity.setName(quarter.buildPeriodName(entity.getYear()));
        }
        if (StrUtil.isBlank(entity.getStartDate())) {
            entity.setStartDate(quarter.buildStartDate(entity.getYear()));
        }
        if (StrUtil.isBlank(entity.getEndDate())) {
            entity.setEndDate(quarter.buildEndDate(entity.getYear()));
        }
        if (entity.getEnabled() == null) {
            entity.setEnabled(EnableEnum.ENABLE_USING.getKey());
        }
    }
}
