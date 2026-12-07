package com.skyeye.finance.credit.service;

import com.skyeye.base.business.service.SkyeyeBusinessService;
import com.skyeye.finance.credit.entity.CustomerCredit;

import java.util.Map;

public interface CustomerCreditService extends SkyeyeBusinessService<CustomerCredit> {

    /**
     * 按额度档案比对本次金额。没有档案时不改原有应收拦截。
     */
    void applyCheck(String customerId, String arBalance, String amount, boolean strict, Map<String, Object> result);
}
