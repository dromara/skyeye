package com.skyeye.material.classenum;

import com.skyeye.common.base.classenum.SkyeyeEnumClass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 库存相关列表的商品范围筛选。仅看当前仓库按「存放商品」配置过滤。
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum StockQueryScope implements SkyeyeEnumClass {

    DEPOT("depot", "仅看当前仓库", true, true),
    ALL("all", "查看所有商品", true, false);

    private String key;

    private String value;

    private Boolean show;

    private Boolean isDefault;
}
