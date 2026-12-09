package com.skyeye.finance.credit.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skyeye.annotation.service.SkyeyeService;
import com.skyeye.base.business.service.impl.SkyeyeBusinessServiceImpl;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.util.mybatisplus.MybatisPlusUtil;
import com.skyeye.common.util.CalculationUtil;
import com.skyeye.finance.constants.IfsConstants;
import com.skyeye.finance.credit.classenum.CreditChangeType;
import com.skyeye.finance.credit.dao.CustomerCreditLogDao;
import com.skyeye.finance.credit.entity.CustomerCreditLog;
import com.skyeye.finance.credit.service.CustomerCreditLogService;
import com.skyeye.rest.crm.customer.service.ICrmCustomerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@SkyeyeService(name = "客户信用额度变更历史", groupName = "财务中枢")
public class CustomerCreditLogServiceImpl extends SkyeyeBusinessServiceImpl<CustomerCreditLogDao, CustomerCreditLog> implements CustomerCreditLogService {

    @Autowired
    private ICrmCustomerService iCrmCustomerService;

    @Override
    public QueryWrapper<CustomerCreditLog> getQueryWrapper(CommonPageInfo commonPageInfo) {
        QueryWrapper<CustomerCreditLog> wrapper = super.getQueryWrapper(commonPageInfo);
        String customerId = StrUtil.blankToDefault(commonPageInfo.getHolderId(), commonPageInfo.getObjectId());
        if (StrUtil.isNotBlank(customerId)) {
            wrapper.eq(MybatisPlusUtil.toColumns(CustomerCreditLog::getHolderId), customerId);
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
    public String netFreezeByFromId(String fromId) {
        if (StrUtil.isBlank(fromId)) {
            return "0";
        }
        QueryWrapper<CustomerCreditLog> wrapper = new QueryWrapper<>();
        wrapper.eq(MybatisPlusUtil.toColumns(CustomerCreditLog::getFromId), fromId);
        String net = "0";
        for (CustomerCreditLog log : list(wrapper)) {
            String changeAmount = StrUtil.blankToDefault(log.getChangeAmount(), "0");
            if (CreditChangeType.FREEZE.getKey().equals(log.getChangeType())) {
                net = CalculationUtil.add(net, changeAmount, IfsConstants.NUM_AFTER_DOT);
            } else if (CreditChangeType.RELEASE.getKey().equals(log.getChangeType())) {
                net = CalculationUtil.subtract(net, changeAmount, IfsConstants.NUM_AFTER_DOT);
            }
        }
        if (CalculationUtil.compareTo(net, "0", IfsConstants.NUM_AFTER_DOT, java.math.RoundingMode.HALF_UP) < 0) {
            return "0";
        }
        return net;
    }
}
