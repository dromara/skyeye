package com.skyeye.material.classenum;

import com.skyeye.common.base.classenum.SkyeyeEnumClass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
/** 余额列表的预警状态。缺货 = 现存低于规格安全库存。 */
public enum StockWarnState implements SkyeyeEnumClass {

    NORMAL(1, "正常", true, true),
    SHORTAGE(2, "缺货", true, false);

    private Integer key;
    private String value;
    private Boolean show;
    private Boolean isDefault;
}
