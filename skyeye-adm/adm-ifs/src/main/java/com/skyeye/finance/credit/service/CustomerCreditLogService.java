package com.skyeye.finance.credit.service;

import com.skyeye.base.business.service.SkyeyeBusinessService;
import com.skyeye.finance.credit.entity.CustomerCreditLog;

public interface CustomerCreditLogService extends SkyeyeBusinessService<CustomerCreditLog> {

    /**
     * 某张来源单据尚未释放的预占金额。
     */
    String netFreezeByFromId(String fromId);
}
