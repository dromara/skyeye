package com.skyeye.supplier.classenum;

import cn.hutool.core.util.StrUtil;
import com.skyeye.common.base.classenum.SkyeyeEnumClass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 供应商评分季度。编码写入 period_code（如 2026-Q4），名称用于展示。
 * <p>
 * 枚举常量名与 key 刻意区分，避免框架按枚举名/key 映射时冲突。
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum SupplierScoreQuarter implements SkyeyeEnumClass {

    FIRST_QUARTER("Q1", "第一季度", "01-01", "03-31", true, true),
    SECOND_QUARTER("Q2", "第二季度", "04-01", "06-30", true, false),
    THIRD_QUARTER("Q3", "第三季度", "07-01", "09-30", true, false),
    FOURTH_QUARTER("Q4", "第四季度", "10-01", "12-31", true, false);

    /** 季度编码，落库 quarter / period_code 后缀 */
    private String key;
    /** 展示名，如「第一季度」 */
    private String value;
    /** 季度开始月日 MM-dd */
    private String startMd;
    /** 季度结束月日 MM-dd */
    private String endMd;
    private Boolean show;
    private Boolean isDefault;

    public static SupplierScoreQuarter getByKey(String key) {
        if (StrUtil.isBlank(key)) {
            return null;
        }
        String code = key.trim().toUpperCase();
        for (SupplierScoreQuarter item : values()) {
            if (item.getKey().equals(code)) {
                return item;
            }
        }
        return null;
    }

    public String buildPeriodCode(String year) {
        return year + "-" + key;
    }

    public String buildPeriodName(String year) {
        return year + "年" + value;
    }

    public String buildStartDate(String year) {
        return year + "-" + startMd;
    }

    public String buildEndDate(String year) {
        return year + "-" + endMd;
    }
}
