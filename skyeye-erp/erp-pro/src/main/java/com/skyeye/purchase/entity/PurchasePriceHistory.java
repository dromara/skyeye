package com.skyeye.purchase.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skyeye.annotation.api.ApiModel;
import com.skyeye.annotation.api.ApiModelProperty;
import com.skyeye.annotation.api.Property;
import com.skyeye.common.entity.features.OperatorUserInfo;
import com.skyeye.material.entity.Material;
import com.skyeye.material.entity.MaterialNorms;
import com.skyeye.supplier.entity.Supplier;
import lombok.Data;

/**
 * 采购历史成交价：采购订单审核通过后按明细回写，只读沉淀。
 */
@Data
@TableName(value = "erp_purchase_price_history", autoResultMap = true)
@ApiModel("采购历史成交价")
public class PurchasePriceHistory extends OperatorUserInfo {

    @TableId("id")
    @ApiModelProperty(value = "主键id")
    private String id;

    @TableField("supplier_id")
    @ApiModelProperty(value = "供应商id", required = "required")
    private String supplierId;

    @TableField(exist = false)
    @Property(value = "供应商")
    private Supplier supplierMation;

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

    @TableField("price")
    @ApiModelProperty(value = "成交不含税单价", required = "required")
    private String price;

    @TableField("tax_rate")
    @ApiModelProperty(value = "税率")
    private String taxRate;

    @TableField("count")
    @ApiModelProperty(value = "成交数量")
    private String count;

    @TableField("order_id")
    @ApiModelProperty(value = "来源采购订单id")
    private String orderId;

    @TableField("order_odd_number")
    @ApiModelProperty(value = "来源采购订单单号")
    private String orderOddNumber;

    @TableField("oper_time")
    @ApiModelProperty(value = "成交日期")
    private String operTime;

    @TableField("tenant_id")
    @Property(value = "租户id")
    private String tenantId;
}
