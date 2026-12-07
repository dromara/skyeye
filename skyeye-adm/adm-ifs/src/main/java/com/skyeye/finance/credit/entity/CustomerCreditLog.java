package com.skyeye.finance.credit.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skyeye.annotation.api.ApiModel;
import com.skyeye.annotation.api.ApiModelProperty;
import com.skyeye.annotation.api.Property;
import com.skyeye.common.entity.features.BaseGeneralInfo;
import com.skyeye.finance.credit.classenum.CreditChangeType;
import lombok.Data;

import java.util.Map;

@Data
@TableName(value = "customer_credit_log", autoResultMap = true)
@ApiModel("客户信用额度变更历史")
public class CustomerCreditLog extends BaseGeneralInfo {

    @TableField(value = "holder_id", updateStrategy = FieldStrategy.NEVER)
    @ApiModelProperty(value = "关联的客户id", required = "required")
    private String holderId;

    @TableField(exist = false)
    @Property(value = "客户")
    private Map<String, Object> holderMation;

    @TableField(value = "holder_key", updateStrategy = FieldStrategy.NEVER)
    @ApiModelProperty(value = "关联的客户className", required = "required")
    private String holderKey;

    @TableField("change_type")
    @ApiModelProperty(value = "变动类型", enumClass = CreditChangeType.class)
    private Integer changeType;

    @TableField("change_amount")
    @ApiModelProperty(value = "变动金额")
    private String changeAmount;

    @TableField("before_limit")
    @ApiModelProperty(value = "变动前额度")
    private String beforeLimit;

    @TableField("after_limit")
    @ApiModelProperty(value = "变动后额度")
    private String afterLimit;

    @TableField("from_id")
    @ApiModelProperty(value = "来源单据")
    private String fromId;
}
