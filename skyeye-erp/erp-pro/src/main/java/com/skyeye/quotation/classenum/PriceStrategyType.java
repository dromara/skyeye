package com.skyeye.quotation.classenum;

import com.skyeye.common.base.classenum.SkyeyeEnumClass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum PriceStrategyType implements SkyeyeEnumClass {

    AGREEMENT(1, "客户协议价", true, true),
    LEVEL(2, "客户等级价", true, false);

    private Integer key;
    private String value;
    private Boolean show;
    private Boolean isDefault;
}
