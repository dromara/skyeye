package com.skyeye.material.service;

import com.skyeye.common.object.InputObject;
import com.skyeye.common.object.OutputObject;

/**
 * 按现有规格库存汇总现存（初始+单据）、占用、在途，并按安全库存给出缺货预警。
 */
public interface StockBalanceService {

    void queryBalanceToList(InputObject inputObject, OutputObject outputObject);
}
