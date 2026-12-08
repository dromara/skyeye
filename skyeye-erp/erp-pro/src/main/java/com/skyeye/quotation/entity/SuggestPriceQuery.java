package com.skyeye.quotation.entity;

import com.skyeye.annotation.api.ApiModel;
import com.skyeye.annotation.api.ApiModelProperty;
import lombok.Data;

@Data
@ApiModel("建议单价查询")
public class SuggestPriceQuery {

    @ApiModelProperty(value = "客户id", required = "required")
    private String holderId;

    @ApiModelProperty(value = "商品id", required = "required")
    private String materialId;

    @ApiModelProperty(value = "规格id", required = "required")
    private String normsId;

    @ApiModelProperty(value = "数量")
    private String count;
}
