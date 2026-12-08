package com.skyeye.quotation.classenum;

import cn.hutool.core.map.MapUtil;
import com.skyeye.common.base.classenum.SkyeyeEnumClass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum PriceSource implements SkyeyeEnumClass {

    AGREEMENT(1, "协议价", true, false),
    LEVEL(2, "等级价", true, false),
    RECENT(3, "最近成交价", true, false),
    RETAIL(4, "零售价", true, true),
    MANUAL(5, "手工", true, false);

    private Integer key;
    private String value;
    private Boolean show;
    private Boolean isDefault;

    public static Map<String, Object> getMation(Integer type) {
        if (type == null) {
            return MapUtil.newHashMap();
        }
        for (PriceSource bean : PriceSource.values()) {
            if (type.equals(bean.getKey())) {
                Map<String, Object> result = new HashMap<>();
                result.put("id", bean.getKey());
                result.put("name", bean.getValue());
                return result;
            }
        }
        return MapUtil.newHashMap();
    }
}
