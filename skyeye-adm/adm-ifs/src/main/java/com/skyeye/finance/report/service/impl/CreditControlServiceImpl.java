package com.skyeye.finance.report.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.common.util.CalculationUtil;
import com.skyeye.common.util.mybatisplus.MybatisPlusUtil;
import com.skyeye.finance.constants.IfsConstants;
import com.skyeye.finance.credit.service.CustomerCreditService;
import com.skyeye.finance.ledger.entity.SubjectBalance;
import com.skyeye.finance.ledger.service.SubjectBalanceService;
import com.skyeye.finance.report.service.CreditControlService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 客户信用前置：按辅助核算客户汇总应收期末净额。
 * 默认 warning；strict=1 且有应收余额时直接拦截。
 */
@Service
public class CreditControlServiceImpl implements CreditControlService {

    @Autowired
    private SubjectBalanceService subjectBalanceService;

    @Autowired
    private CustomerCreditService customerCreditService;

    @Override
    public void checkCustomerCredit(InputObject inputObject, OutputObject outputObject) {
        Map<String, Object> params = inputObject.getParams();
        String customerId = params.get("customerId").toString();
        String setOfBooksId = params.get("setOfBooksId").toString();
        String periodCode = params.get("periodCode").toString();
        String amount = params.get("amount").toString();

        // 只汇总应收账款 1122（客户辅助），与往来账龄口径一致；贷方大于借方时余额为负，表示预收/多收，不拦截
        QueryWrapper<SubjectBalance> qw = new QueryWrapper<>();
        qw.eq(MybatisPlusUtil.toColumns(SubjectBalance::getAuxCustomerId), customerId);
        qw.likeRight(MybatisPlusUtil.toColumns(SubjectBalance::getSubjectNum), "1122");
        if (StrUtil.isNotBlank(setOfBooksId)) {
            qw.eq(MybatisPlusUtil.toColumns(SubjectBalance::getSetOfBooksId), setOfBooksId);
        }
        if (StrUtil.isNotBlank(periodCode)) {
            qw.eq(MybatisPlusUtil.toColumns(SubjectBalance::getPeriodCode), periodCode);
        }
        List<SubjectBalance> list = subjectBalanceService.list(qw);
        String arBalance = "0";
        for (SubjectBalance b : list) {
            String net = CalculationUtil.subtract(
                StrUtil.blankToDefault(b.getEndDebit(), "0"),
                StrUtil.blankToDefault(b.getEndCredit(), "0"), IfsConstants.NUM_AFTER_DOT);
            arBalance = CalculationUtil.add(arBalance, net, IfsConstants.NUM_AFTER_DOT);
        }
        boolean strict = "1".equals(String.valueOf(params.getOrDefault("strict", "0")));
        Map<String, Object> result = new HashMap<>();
        result.put("customerId", customerId);
        String fromId = params.get("fromId") == null ? "" : params.get("fromId").toString();
        customerCreditService.applyCheck(customerId, arBalance, amount, strict, fromId, result);
        outputObject.setBean(result);
    }

    @Override
    public void changeCustomerCreditFreeze(InputObject inputObject, OutputObject outputObject) {
        Map<String, Object> params = inputObject.getParams();
        String customerId = String.valueOf(params.get("customerId"));
        String amount = params.get("amount") == null ? "0" : params.get("amount").toString();
        boolean release = "1".equals(String.valueOf(params.get("release")));
        String fromId = params.get("fromId") == null ? "" : params.get("fromId").toString();
        String remark = params.get("remark") == null ? "" : params.get("remark").toString();
        String freezeAmount = customerCreditService.changeFreeze(customerId, amount, release, fromId, remark);
        Map<String, Object> result = new HashMap<>();
        result.put("customerId", customerId);
        result.put("freezeAmount", freezeAmount);
        outputObject.setBean(result);
    }

}
