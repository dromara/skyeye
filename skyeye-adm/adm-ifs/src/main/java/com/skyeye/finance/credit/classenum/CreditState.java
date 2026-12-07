package com.skyeye.finance.credit.classenum;

import com.skyeye.common.base.classenum.SkyeyeEnumClass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum CreditState implements SkyeyeEnumClass {

    NORMAL(1, "正常", true, true),
    WARN(2, "预警", true, false),
    OVER(3, "超额", true, false);

    private Integer key;
    private String value;
    private Boolean show;
    private Boolean isDefault;
}
