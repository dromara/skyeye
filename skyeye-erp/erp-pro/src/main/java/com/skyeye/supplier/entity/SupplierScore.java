package com.skyeye.supplier.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skyeye.annotation.api.ApiModel;
import com.skyeye.annotation.api.ApiModelProperty;
import com.skyeye.annotation.api.Property;
import com.skyeye.annotation.unique.UniqueField;
import com.skyeye.common.entity.features.OperatorUserInfo;
import com.skyeye.supplier.classenum.SupplierLevel;
import lombok.Data;

/**
 * 供应商期间评分。同一供应商同一评分期间唯一。
 */
@Data
@UniqueField({"supplierId", "periodId"})
@TableName(value = "erp_supplier_score", autoResultMap = true)
@ApiModel("供应商评分")
public class SupplierScore extends OperatorUserInfo {

    @TableId("id")
    @ApiModelProperty(value = "主键id。为空时新增，不为空时编辑")
    private String id;

    @TableField("supplier_id")
    @ApiModelProperty(value = "供应商id", required = "required")
    private String supplierId;

    @TableField(exist = false)
    @Property(value = "供应商")
    private Supplier supplierMation;

    @TableField("period_id")
    @ApiModelProperty(value = "评分期间id", required = "required")
    private String periodId;

    @TableField(exist = false)
    @Property(value = "评分期间")
    private SupplierScorePeriod periodMation;

    @TableField("period")
    @ApiModelProperty(value = "期间编码冗余，如 2026-Q4")
    private String period;

    @TableField("qualify_rate")
    @ApiModelProperty(value = "合格率(%)", required = "required,double")
    private String qualifyRate;

    @TableField("on_time_rate")
    @ApiModelProperty(value = "准时交付率(%)", required = "required,double")
    private String onTimeRate;

    @TableField("response_score")
    @ApiModelProperty(value = "响应速度评分(0-100)", required = "required,num")
    private Integer responseScore;

    @TableField("price_score")
    @ApiModelProperty(value = "价格竞争力评分(0-100)", required = "required,num")
    private Integer priceScore;

    @TableField("total_score")
    @ApiModelProperty(value = "综合得分")
    private String totalScore;

    @TableField("level")
    @ApiModelProperty(value = "评级", enumClass = SupplierLevel.class)
    private Integer level;

    @TableField("evaluator_id")
    @ApiModelProperty(value = "评分人id")
    private String evaluatorId;

    @TableField(exist = false)
    @Property(value = "评分人")
    private java.util.Map<String, Object> evaluatorMation;

    @TableField("remark")
    @ApiModelProperty(value = "评价说明")
    private String remark;

    @TableField("tenant_id")
    @Property(value = "租户id")
    private String tenantId;
}
