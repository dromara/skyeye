package com.skyeye.finance.credit.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skyeye.annotation.api.ApiModel;
import com.skyeye.annotation.api.ApiModelProperty;
import com.skyeye.annotation.api.Property;
import com.skyeye.annotation.cache.RedisCacheField;
import com.skyeye.annotation.unique.UniqueField;
import com.skyeye.common.entity.features.BaseGeneralInfo;
import com.skyeye.finance.credit.classenum.CreditCheckMode;
import com.skyeye.finance.credit.classenum.CreditState;
import lombok.Data;

import java.util.Map;

@Data
@UniqueField(value = {"holderId"}, message = "该客户已存在信用额度信息")
@RedisCacheField(name = "ifs:customerCredit")
@TableName(value = "customer_credit", autoResultMap = true)
@ApiModel("客户信用额度")
public class CustomerCredit extends BaseGeneralInfo {

    @TableField(value = "holder_id", updateStrategy = FieldStrategy.NEVER)
    @ApiModelProperty(value = "关联的客户id", required = "required")
    private String holderId;

    @TableField(exist = false)
    @Property(value = "客户")
    private Map<String, Object> holderMation;

    @TableField(value = "holder_key", updateStrategy = FieldStrategy.NEVER)
    @ApiModelProperty(value = "关联的客户className", required = "required")
    private String holderKey;

    @TableField("credit_limit")
    @ApiModelProperty(value = "信用额度", required = "required")
    private String creditLimit;

    @TableField("used_amount")
    @ApiModelProperty(value = "已用额度")
    private String usedAmount;

    @TableField("freeze_amount")
    @ApiModelProperty(value = "冻结/预占金额")
    private String freezeAmount;

    @TableField("check_mode")
    @ApiModelProperty(value = "超额控制方式", enumClass = CreditCheckMode.class)
    private Integer checkMode;

    @TableField("credit_state")
    @ApiModelProperty(value = "信用状态", enumClass = CreditState.class)
    private Integer creditState;
}
