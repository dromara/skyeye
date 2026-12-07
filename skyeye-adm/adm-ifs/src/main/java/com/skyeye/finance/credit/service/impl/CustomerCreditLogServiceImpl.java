package com.skyeye.finance.credit.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.skyeye.annotation.service.SkyeyeService;
import com.skyeye.base.business.service.impl.SkyeyeBusinessServiceImpl;
import com.skyeye.common.entity.search.CommonPageInfo;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.util.mybatisplus.MybatisPlusUtil;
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
}
