package com.skyeye.supplier.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skyeye.annotation.api.ApiModel;
import com.skyeye.annotation.api.ApiModelProperty;
import com.skyeye.annotation.unique.UniqueField;
import com.skyeye.common.entity.features.BaseGeneralInfo;
import com.skyeye.common.enumeration.EnableEnum;
import com.skyeye.supplier.classenum.SupplierScoreQuarter;
import lombok.Data;

/**
 * 供应商评分期间主数据。评分单从此处选择，避免手填年份/季度。
 */
@Data
@UniqueField({"periodCode"})
@TableName(value = "erp_supplier_score_period", autoResultMap = true)
@ApiModel("供应商评分期间")
public class SupplierScorePeriod extends BaseGeneralInfo {

    @TableField("period_code")
    @ApiModelProperty(value = "期间编码，如 2026-Q4", required = "required")
    private String periodCode;

    @TableField("year")
    @ApiModelProperty(value = "年份", required = "required")
    private String year;

    @TableField("quarter")
    @ApiModelProperty(value = "季度", enumClass = SupplierScoreQuarter.class, required = "required")
    private String quarter;

    @TableField("start_date")
    @ApiModelProperty(value = "开始日期")
    private String startDate;

    @TableField("end_date")
    @ApiModelProperty(value = "结束日期")
    private String endDate;

    @TableField("enabled")
    @ApiModelProperty(value = "启用状态", required = "required,num", enumClass = EnableEnum.class)
    private Integer enabled;
}
