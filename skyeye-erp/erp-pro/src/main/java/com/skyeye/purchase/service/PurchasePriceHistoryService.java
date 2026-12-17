package com.skyeye.purchase.service;

import com.skyeye.base.business.service.SkyeyeBusinessService;
import com.skyeye.purchase.entity.PurchaseOrder;
import com.skyeye.purchase.entity.PurchasePriceHistory;

public interface PurchasePriceHistoryService extends SkyeyeBusinessService<PurchasePriceHistory> {

    /**
     * 采购订单审核通过后回写历史价；同一订单先删后写，保证可重复触发。
     */
    void writeByPurchaseOrder(PurchaseOrder order);
}
