package com.skyeye.quotation.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skyeye.annotation.api.ApiModel;
import com.skyeye.annotation.api.ApiModelProperty;
import com.skyeye.annotation.api.Property;
import com.skyeye.common.entity.features.SkyeyeLinkData;
import com.skyeye.material.entity.Material;
import com.skyeye.material.entity.MaterialNorms;
import com.skyeye.quotation.classenum.PriceSource;
import lombok.Data;

import java.util.Map;

@Data
@TableName(value = "erp_quotation_item", autoResultMap = true)
@ApiModel("销售报价单明细")
public class QuotationItem extends SkyeyeLinkData {

    @TableField("material_id")
    @ApiModelProperty(value = "商品id", required = "required")
    private String materialId;

    @TableField(exist = false)
    @Property(value = "商品")
    private Material materialMation;

    @TableField("norms_id")
    @ApiModelProperty(value = "规格id", required = "required")
    private String normsId;

    @TableField(exist = false)
    @Property(value = "规格")
    private MaterialNorms normsMation;

    @TableField("oper_number")
    @ApiModelProperty(value = "数量", required = "required,num")
    private String operNumber;

    @TableField("price")
    @ApiModelProperty(value = "不含税单价", required = "double")
    private String price;

    @TableField("tax_rate")
    @ApiModelProperty(value = "税率(%)", defaultValue = "0")
    private String taxRate;

    @TableField("total_price")
    @ApiModelProperty(value = "不含税金额")
    private String totalPrice;

    @TableField("tax_money")
    @ApiModelProperty(value = "税额")
    private String taxMoney;

    @TableField("tax_total_price")
    @ApiModelProperty(value = "价税合计")
    private String taxTotalPrice;

    @TableField("price_source")
    @ApiModelProperty(value = "取价来源", enumClass = PriceSource.class)
    private Integer priceSource;

    @TableField(exist = false)
    @Property(value = "取价来源信息")
    private Map<String, Object> priceSourceMation;
}
