package com.skyeye.finance.credit.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skyeye.annotation.service.SkyeyeService;
import com.skyeye.base.business.service.impl.SkyeyeBusinessServiceImpl;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.util.CalculationUtil;
import com.skyeye.common.util.mybatisplus.MybatisPlusUtil;
import com.skyeye.exception.CustomException;
import com.skyeye.finance.constants.IfsConstants;
import com.skyeye.finance.credit.classenum.CreditChangeType;
import com.skyeye.finance.credit.classenum.CreditCheckMode;
import com.skyeye.finance.credit.classenum.CreditState;
import com.skyeye.finance.credit.dao.CustomerCreditDao;
import com.skyeye.finance.credit.entity.CustomerCredit;
import com.skyeye.finance.credit.entity.CustomerCreditLog;
import com.skyeye.finance.credit.service.CustomerCreditLogService;
import com.skyeye.finance.credit.service.CustomerCreditService;
import com.skyeye.rest.crm.customer.service.ICrmCustomerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

@Service
@SkyeyeService(name = "客户信用额度", groupName = "财务中枢")
public class CustomerCreditServiceImpl extends SkyeyeBusinessServiceImpl<CustomerCreditDao, CustomerCredit> implements CustomerCreditService {

    @Autowired
    private CustomerCreditLogService customerCreditLogService;

    @Autowired
    private ICrmCustomerService iCrmCustomerService;

    @Override
    public QueryWrapper<CustomerCredit> getQueryWrapper(CommonPageInfo commonPageInfo) {
        QueryWrapper<CustomerCredit> wrapper = super.getQueryWrapper(commonPageInfo);
        String customerId = StrUtil.blankToDefault(commonPageInfo.getHolderId(), commonPageInfo.getObjectId());
        if (StrUtil.isNotBlank(customerId)) {
            wrapper.eq(MybatisPlusUtil.toColumns(CustomerCredit::getHolderId), customerId);
        }
        return wrapper;
    }

    @Override
    public List<Map<String, Object>> queryPageDataList(InputObject inputObject) {
        List<Map<String, Object>> beans = super.queryPageDataList(inputObject);
        iCrmCustomerService.setMationForMap(beans, "holderId", "holderMation");
        return beans;
    }

    @Override
    public CustomerCredit selectById(String id) {
        CustomerCredit entity = super.selectById(id);
        iCrmCustomerService.setDataMation(entity, CustomerCredit::getHolderId);
        return entity;
    }

    @Override
    public void createPrepose(CustomerCredit entity) {
        fillDefault(entity);
        if (StrUtil.isBlank(entity.getName())) {
            entity.setName("客户信用");
        }
    }

    @Override
    public void createPostpose(CustomerCredit entity, String userId) {
        writeAdjustLog(entity, "0", entity.getCreditLimit(), "新增信用额度");
    }

    @Override
    public void updatePrepose(CustomerCredit entity) {
        CustomerCredit old = selectById(entity.getId());
        if (old == null) {
            return;
        }
        if (StrUtil.isBlank(entity.getHolderId())) {
            entity.setHolderId(old.getHolderId());
        }
        if (StrUtil.isBlank(entity.getHolderKey())) {
            entity.setHolderKey(old.getHolderKey());
        }
        if (StrUtil.isBlank(entity.getUsedAmount())) {
            entity.setUsedAmount(old.getUsedAmount());
        }
        if (StrUtil.isBlank(entity.getFreezeAmount())) {
            entity.setFreezeAmount(old.getFreezeAmount());
        }
        if (entity.getCreditState() == null) {
            entity.setCreditState(old.getCreditState());
        }
        if (entity.getCheckMode() == null) {
            entity.setCheckMode(old.getCheckMode());
        }
        if (StrUtil.isBlank(entity.getName())) {
            entity.setName(old.getName());
        }
        String before = StrUtil.blankToDefault(old.getCreditLimit(), "0");
        String after = StrUtil.blankToDefault(entity.getCreditLimit(), before);
        if (CalculationUtil.compareTo(before, after, IfsConstants.NUM_AFTER_DOT, RoundingMode.HALF_UP) != 0) {
            writeAdjustLog(entity, before, after, "调整信用额度");
        }
    }

    @Override
    public void applyCheck(String customerId, String arBalance, String amount, boolean strict, String fromId, Map<String, Object> result) {
        CustomerCredit credit = getByCustomerId(customerId);
        String freezeAmount = credit == null ? "0" : StrUtil.blankToDefault(credit.getFreezeAmount(), "0");
        result.put("arBalance", arBalance);
        result.put("usedAmount", arBalance);
        result.put("freezeAmount", freezeAmount);
        if (credit == null) {
            boolean hasAr = CalculationUtil.compareTo(arBalance, "0", IfsConstants.NUM_AFTER_DOT, RoundingMode.HALF_UP) > 0;
            result.put("allowed", !strict || !hasAr);
            result.put("overAmount", "0");
            result.put("message", hasAr ? "客户存在应收账款余额，请关注信用风险" : "信用检查通过");
            if (strict && hasAr) {
                throw new CustomException("客户应收未清，禁止发货/下单，余额=" + arBalance);
            }
            return;
        }
        String limit = StrUtil.blankToDefault(credit.getCreditLimit(), "0");
        String countedFreeze = freezeAmount;
        if (StrUtil.isNotBlank(fromId)) {
            countedFreeze = CalculationUtil.subtract(freezeAmount, customerCreditLogService.netFreezeByFromId(fromId), IfsConstants.NUM_AFTER_DOT);
            if (CalculationUtil.compareTo(countedFreeze, "0", IfsConstants.NUM_AFTER_DOT, RoundingMode.HALF_UP) < 0) {
                countedFreeze = "0";
            }
        }
        String exposure = CalculationUtil.add(arBalance, countedFreeze, IfsConstants.NUM_AFTER_DOT);
        exposure = CalculationUtil.add(exposure, StrUtil.blankToDefault(amount, "0"), IfsConstants.NUM_AFTER_DOT);
        String overAmount = CalculationUtil.subtract(exposure, limit, IfsConstants.NUM_AFTER_DOT);
        boolean over = CalculationUtil.compareTo(overAmount, "0", IfsConstants.NUM_AFTER_DOT, RoundingMode.HALF_UP) > 0;
        String warnLine = CalculationUtil.multiply(limit, "0.8", IfsConstants.NUM_AFTER_DOT);
        int state = CreditState.NORMAL.getKey();
        if (over) {
            state = CreditState.OVER.getKey();
        } else if (CalculationUtil.compareTo(exposure, warnLine, IfsConstants.NUM_AFTER_DOT, RoundingMode.HALF_UP) >= 0
            && CalculationUtil.compareTo(limit, "0", IfsConstants.NUM_AFTER_DOT, RoundingMode.HALF_UP) > 0) {
            state = CreditState.WARN.getKey();
        }
        credit.setUsedAmount(arBalance);
        credit.setCreditState(state);
        updateById(credit);
        refreshCache(credit.getId());

        boolean lock = CreditCheckMode.LOCK.getKey().equals(credit.getCheckMode());
        result.put("creditLimit", limit);
        result.put("checkMode", credit.getCheckMode());
        result.put("creditState", state);
        result.put("overAmount", over ? overAmount : "0");
        result.put("allowed", !over || !lock);
        if (over && lock) {
            throw new CustomException("客户信用额度不足，超额=" + overAmount);
        }
        result.put("message", over ? "客户信用额度超额，当前为提醒模式" : "信用检查通过");
    }

    @Override
    @Transactional(value = TRANSACTION_MANAGER_VALUE, rollbackFor = Exception.class)
    public String changeFreeze(String customerId, String amount, boolean release, String fromId, String remark) {
        CustomerCredit credit = getByCustomerId(customerId);
        if (credit == null) {
            return "0";
        }
        String changeAmount = StrUtil.blankToDefault(amount, "0");
        if (release) {
            String occupied = customerCreditLogService.netFreezeByFromId(fromId);
            if (CalculationUtil.compareTo(changeAmount, occupied, IfsConstants.NUM_AFTER_DOT, RoundingMode.HALF_UP) > 0) {
                changeAmount = occupied;
            }
        } else if (StrUtil.isNotBlank(fromId)) {
            String occupied = customerCreditLogService.netFreezeByFromId(fromId);
            changeAmount = CalculationUtil.subtract(changeAmount, occupied, IfsConstants.NUM_AFTER_DOT);
        }
        if (CalculationUtil.compareTo(changeAmount, "0", IfsConstants.NUM_AFTER_DOT, RoundingMode.HALF_UP) <= 0) {
            return StrUtil.blankToDefault(credit.getFreezeAmount(), "0");
        }
        String before = StrUtil.blankToDefault(credit.getFreezeAmount(), "0");
        if (release && CalculationUtil.compareTo(changeAmount, before, IfsConstants.NUM_AFTER_DOT, RoundingMode.HALF_UP) > 0) {
            changeAmount = before;
        }
        if (CalculationUtil.compareTo(changeAmount, "0", IfsConstants.NUM_AFTER_DOT, RoundingMode.HALF_UP) <= 0) {
            return before;
        }
        String after = release
            ? CalculationUtil.subtract(before, changeAmount, IfsConstants.NUM_AFTER_DOT)
            : CalculationUtil.add(before, changeAmount, IfsConstants.NUM_AFTER_DOT);
        if (CalculationUtil.compareTo(after, "0", IfsConstants.NUM_AFTER_DOT, RoundingMode.HALF_UP) < 0) {
            after = "0";
        }
        credit.setFreezeAmount(after);
        updateById(credit);
        refreshCache(credit.getId());
        writeFreezeLog(credit, before, after, changeAmount, release, fromId, remark);
        return after;
    }

    private void fillDefault(CustomerCredit entity) {
        if (StrUtil.isBlank(entity.getCreditLimit())) {
            entity.setCreditLimit("0");
        }
        if (StrUtil.isBlank(entity.getUsedAmount())) {
            entity.setUsedAmount("0");
        }
        if (StrUtil.isBlank(entity.getFreezeAmount())) {
            entity.setFreezeAmount("0");
        }
        if (entity.getCheckMode() == null) {
            entity.setCheckMode(CreditCheckMode.WARN.getKey());
        }
        if (entity.getCreditState() == null) {
            entity.setCreditState(CreditState.NORMAL.getKey());
        }
    }

    private CustomerCredit getByCustomerId(String customerId) {
        QueryWrapper<CustomerCredit> wrapper = new QueryWrapper<>();
        wrapper.eq(MybatisPlusUtil.toColumns(CustomerCredit::getHolderId), customerId);
        return getOne(wrapper, false);
    }

    private void writeAdjustLog(CustomerCredit credit, String before, String after, String remark) {
        CustomerCreditLog log = new CustomerCreditLog();
        log.setName(remark);
        log.setHolderId(credit.getHolderId());
        log.setHolderKey(credit.getHolderKey());
        log.setChangeType(CreditChangeType.ADJUST.getKey());
        log.setBeforeLimit(before);
        log.setAfterLimit(after);
        log.setChangeAmount(CalculationUtil.subtract(after, before, IfsConstants.NUM_AFTER_DOT));
        log.setRemark(remark);
        Map<String, Object> user = InputObject.getLogParamsStatic();
        String userId = user.get("id").toString();
        customerCreditLogService.createEntity(log, userId);
    }

    private void writeFreezeLog(CustomerCredit credit, String before, String after, String changeAmount,
                                boolean release, String fromId, String remark) {
        CustomerCreditLog log = new CustomerCreditLog();
        String text = StrUtil.blankToDefault(remark, release ? "释放信用预占" : "预占信用额度");
        log.setName(text);
        log.setHolderId(credit.getHolderId());
        log.setHolderKey(credit.getHolderKey());
        log.setChangeType(release ? CreditChangeType.RELEASE.getKey() : CreditChangeType.FREEZE.getKey());
        log.setBeforeLimit(before);
        log.setAfterLimit(after);
        log.setChangeAmount(changeAmount);
        log.setFromId(fromId);
        log.setRemark(text);
        Map<String, Object> user = InputObject.getLogParamsStatic();
        String userId = user == null || user.get("id") == null ? "" : user.get("id").toString();
        customerCreditLogService.createEntity(log, userId);
    }
}
