package com.skyeye.quotation.classenum;

import com.skyeye.common.base.classenum.SkyeyeEnumClass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum QuotationFromType implements SkyeyeEnumClass {

    MANUAL(1, "手工", true, true),
    OPPORTUNITY(2, "商机", true, false);

    private Integer key;
    private String value;
    private Boolean show;
    private Boolean isDefault;
}
