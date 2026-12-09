package com.skyeye.finance.credit.service;

import com.skyeye.base.business.service.SkyeyeBusinessService;
import com.skyeye.finance.credit.entity.CustomerCredit;

import java.util.Map;

public interface CustomerCreditService extends SkyeyeBusinessService<CustomerCredit> {

    /**
     * 按额度档案比对本次金额。没有档案时不改原有应收拦截。
     */
    void applyCheck(String customerId, String arBalance, String amount, boolean strict, String fromId, Map<String, Object> result);

    /**
     * 按来源单据预占或释放冻结金额。没有信用档案时不处理。同一单据重复预占、超额释放都会按已记账金额截断。
     *
     * @return 处理后的冻结金额
     */
    String changeFreeze(String customerId, String amount, boolean release, String fromId, String remark);
}
