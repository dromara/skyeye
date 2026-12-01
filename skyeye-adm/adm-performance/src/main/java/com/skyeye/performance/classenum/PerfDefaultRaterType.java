package com.skyeye.performance.classenum;

import cn.hutool.core.map.MapUtil;
import com.skyeye.common.base.classenum.SkyeyeEnumClass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

/**
 * 360默认评价人：被考核人 / 直接上级 / 指定用户
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum PerfDefaultRaterType implements SkyeyeEnumClass {

    ASSESSED("assessed", "被考核人", true, false),
    LEADER("leader", "直接上级", true, false),
    USER("user", "指定用户", true, false);

    private String key;
    private String value;
    private Boolean show;
    private Boolean isDefault;

    public static Map<String, Object> getMation(String type) {
        for (PerfDefaultRaterType bean : PerfDefaultRaterType.values()) {
            if (bean.getKey().equals(type)) {
                Map<String, Object> result = new HashMap<>();
                result.put("id", bean.getKey());
                result.put("name", bean.getValue());
                return result;
            }
        }
        return MapUtil.newHashMap();
    }
}
