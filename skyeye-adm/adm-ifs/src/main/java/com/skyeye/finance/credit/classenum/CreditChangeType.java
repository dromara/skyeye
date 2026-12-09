package com.skyeye.finance.credit.classenum;

import com.skyeye.common.base.classenum.SkyeyeEnumClass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum CreditChangeType implements SkyeyeEnumClass {

    ADJUST(1, "额度调整", true, true),
    FREEZE(2, "预占", true, false),
    RELEASE(3, "释放", true, false);

    private Integer key;
    private String value;
    private Boolean show;
    private Boolean isDefault;
}
