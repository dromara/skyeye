package com.skyeye.quotation.service;

import com.skyeye.base.business.service.SkyeyeBusinessService;
import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;
import com.skyeye.quotation.entity.PriceStrategy;

import java.util.Map;

public interface PriceStrategyService extends SkyeyeBusinessService<PriceStrategy> {

    void calcSuggestPrice(InputObject inputObject, OutputObject outputObject);

    Map<String, Object> calcSuggestPrice(String holderId, String materialId, String normsId);
}
