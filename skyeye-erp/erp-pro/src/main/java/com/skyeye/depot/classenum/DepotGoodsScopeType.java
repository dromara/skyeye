package com.skyeye.depot.classenum;

import com.skyeye.common.base.classenum.SkyeyeEnumClass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 仓库存放范围。指定规格按明细表；全部商品且自动加入时，新商品也算这个仓库的。
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum DepotGoodsScopeType implements SkyeyeEnumClass {

    SPECIFIED(1, "指定商品规格", true, true),
    ALL(2, "全部商品", true, false);

    private Integer key;

    private String value;

    private Boolean show;

    private Boolean isDefault;
}
