package com.skyeye.quotation.service.impl;

import com.skyeye.annotation.service.SkyeyeService;
import com.skyeye.base.business.service.impl.SkyeyeLinkDataServiceImpl;
import com.skyeye.quotation.dao.QuotationItemDao;
import com.skyeye.quotation.entity.QuotationItem;
import com.skyeye.quotation.service.QuotationItemService;
import org.springframework.stereotype.Service;

@Service
@SkyeyeService(name = "销售报价明细", groupName = "销售模块", manageShow = false)
public class QuotationItemServiceImpl extends SkyeyeLinkDataServiceImpl<QuotationItemDao, QuotationItem> implements QuotationItemService {
}
