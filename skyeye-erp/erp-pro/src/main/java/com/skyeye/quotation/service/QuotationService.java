package com.skyeye.quotation.service;

import com.skyeye.base.business.service.SkyeyeBusinessService;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.quotation.entity.Quotation;

public interface QuotationService extends SkyeyeBusinessService<Quotation> {

    void invalidQuotation(InputObject inputObject, OutputObject outputObject);

    void insertQuotationToSalesOrder(InputObject inputObject, OutputObject outputObject);
}
