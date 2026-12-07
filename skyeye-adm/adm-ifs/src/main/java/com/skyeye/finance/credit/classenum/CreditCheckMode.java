package com.skyeye.finance.credit.classenum;

import com.skyeye.common.base.classenum.SkyeyeEnumClass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum CreditCheckMode implements SkyeyeEnumClass {

    WARN(1, "仅提醒", true, true),
    LOCK(2, "锁定拦截", true, false);

    private Integer key;
    private String value;
    private Boolean show;
    private Boolean isDefault;
}
