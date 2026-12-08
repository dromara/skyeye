package com.skyeye.quotation.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skyeye.annotation.api.ApiModel;
import com.skyeye.annotation.api.ApiModelProperty;
import com.skyeye.annotation.api.Property;
import com.skyeye.annotation.cache.RedisCacheField;
import com.skyeye.common.entity.features.SkyeyeFlowable;
import com.skyeye.quotation.classenum.QuotationFromType;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@RedisCacheField(name = "erp:quotation")
@TableName(value = "erp_quotation_head", autoResultMap = true)
@ApiModel("销售报价单")
public class Quotation extends SkyeyeFlowable {

    @TableField("`name`")
    @ApiModelProperty(value = "报价主题", fuzzyLike = true)
    private String name;

    @TableField("remark")
    @ApiModelProperty(value = "相关描述")
    private String remark;

    @TableField("holder_id")
    @ApiModelProperty(value = "客户id", required = "required")
    private String holderId;

    @TableField(exist = false)
    @Property(value = "客户")
    private Map<String, Object> holderMation;

    @TableField("holder_key")
    @ApiModelProperty(value = "客户className", required = "required")
    private String holderKey;

    @TableField("project_id")
    @ApiModelProperty(value = "关联项目id")
    private String projectId;

    @TableField(exist = false)
    @Property(value = "关联项目信息")
    private Map<String, Object> projectMation;

    @TableField("oper_time")
    @ApiModelProperty(value = "报价日期", required = "required")
    private String operTime;

    @TableField("valid_until")
    @ApiModelProperty(value = "报价有效期至")
    private String validUntil;

    @TableField("salesman")
    @ApiModelProperty(value = "业务员id")
    private String salesman;

    @TableField(exist = false)
    @Property(value = "业务员信息")
    private Map<String, Object> salesmanMation;

    @TableField("department_id")
    @ApiModelProperty(value = "部门id")
    private String departmentId;

    @TableField(exist = false)
    @Property(value = "部门信息")
    private Map<String, Object> departmentMation;

    @TableField("discount")
    @ApiModelProperty(value = "优惠率", defaultValue = "0")
    private String discount;

    @TableField("discount_money")
    @ApiModelProperty(value = "优惠金额", defaultValue = "0")
    private String discountMoney;

    @TableField("total_price")
    @ApiModelProperty(value = "合计总金额")
    private String totalPrice;

    @TableField("from_type_id")
    @ApiModelProperty(value = "来源类型", enumClass = QuotationFromType.class)
    private Integer fromTypeId;

    @TableField("from_id")
    @ApiModelProperty(value = "来源单据id")
    private String fromId;

    @TableField(exist = false)
    @Property(value = "来源单据信息")
    private Map<String, Object> fromMation;

    @TableField("to_order_id")
    @ApiModelProperty(value = "转出的销售订单id")
    private String toOrderId;

    @TableField(exist = false)
    @ApiModelProperty(value = "报价明细，json串", required = "required,json")
    private List<QuotationItem> itemList;
}
