package com.skyeye.supplier.classenum;

import com.skyeye.common.base.classenum.SkyeyeEnumClass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
/** 供应商综合评级。常量名与 value 刻意区分，避免枚举注册时丢掉 name。 */
public enum SupplierLevel implements SkyeyeEnumClass {

    LEVEL_A(1, "A", true, true),
    LEVEL_B(2, "B", true, false),
    LEVEL_C(3, "C", true, false),
    LEVEL_D(4, "D", true, false);

    private Integer key;
    private String value;
    private Boolean show;
    private Boolean isDefault;
}
