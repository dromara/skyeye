package com.skyeye.quotation.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skyeye.annotation.api.ApiModel;
import com.skyeye.annotation.api.ApiModelProperty;
import com.skyeye.annotation.api.Property;
import com.skyeye.annotation.cache.RedisCacheField;
import com.skyeye.common.entity.features.BaseGeneralInfo;
import com.skyeye.common.enumeration.WhetherEnum;
import com.skyeye.quotation.classenum.PriceMode;
import com.skyeye.quotation.classenum.PriceStrategyType;
import lombok.Data;

import java.util.Map;

@Data
@RedisCacheField(name = "erp:priceStrategy")
@TableName(value = "erp_price_strategy", autoResultMap = true)
@ApiModel("价格策略")
public class PriceStrategy extends BaseGeneralInfo {

    @TableField("strategy_type")
    @ApiModelProperty(value = "策略类型", enumClass = PriceStrategyType.class, required = "required,num")
    private Integer strategyType;

    @TableField("holder_id")
    @ApiModelProperty(value = "客户id，客户协议价时填写")
    private String holderId;

    @TableField(exist = false)
    @Property(value = "客户")
    private Map<String, Object> holderMation;

    @TableField("holder_key")
    @ApiModelProperty(value = "客户className")
    private String holderKey;

    @TableField("holder_level_id")
    @ApiModelProperty(value = "客户分类id，等级价时填写，对应客户的客户分类")
    private String holderLevelId;

    @TableField("material_id")
    @ApiModelProperty(value = "商品id，空表示全部商品")
    private String materialId;

    @TableField(exist = false)
    @Property(value = "商品")
    private Map<String, Object> materialMation;

    @TableField("norms_id")
    @ApiModelProperty(value = "规格id")
    private String normsId;

    @TableField("price")
    @ApiModelProperty(value = "策略单价或折扣率", required = "required,double")
    private String price;

    @TableField("price_mode")
    @ApiModelProperty(value = "定价方式", enumClass = PriceMode.class, required = "required,num")
    private Integer priceMode;

    @TableField("start_date")
    @ApiModelProperty(value = "生效开始日期")
    private String startDate;

    @TableField("end_date")
    @ApiModelProperty(value = "生效结束日期")
    private String endDate;

    @TableField("enabled")
    @ApiModelProperty(value = "是否启用", enumClass = WhetherEnum.class)
    private Integer enabled;
}
