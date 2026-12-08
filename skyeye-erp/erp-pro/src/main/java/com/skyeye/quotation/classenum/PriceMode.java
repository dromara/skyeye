package com.skyeye.quotation.classenum;

import com.skyeye.common.base.classenum.SkyeyeEnumClass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum PriceMode implements SkyeyeEnumClass {

    FIXED(1, "固定价", true, true),
    RATE(2, "折扣率", true, false);

    private Integer key;
    private String value;
    private Boolean show;
    private Boolean isDefault;
}
