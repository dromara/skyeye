package com.skyeye.depot.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skyeye.annotation.api.ApiModel;
import com.skyeye.annotation.api.ApiModelProperty;
import com.skyeye.annotation.api.Property;
import com.skyeye.annotation.unique.UniqueField;
import com.skyeye.common.entity.CommonInfo;
import com.skyeye.depot.classenum.DepotGoodsScopeType;
import lombok.Data;

import java.util.List;

/**
 * 仓库存放范围，一个仓库一行。
 * 指定规格看 goodsList；全部商品不存明细，新建商品也算这个仓库的。
 */
@Data
@UniqueField("depotId")
@TableName(value = "erp_depot_goods_scope", autoResultMap = true)
@ApiModel("仓库存放范围")
public class DepotGoodsScope extends CommonInfo {

    @TableId("id")
    @ApiModelProperty("主键id。为空时新增，不为空时编辑")
    private String id;

    @TableField(value = "depot_id")
    @ApiModelProperty(value = "仓库id", required = "required")
    private String depotId;

    @TableField(value = "scope_type")
    @ApiModelProperty(value = "存放范围", enumClass = DepotGoodsScopeType.class, required = "required,num")
    private Integer scopeType;

    @TableField(exist = false)
    @ApiModelProperty(value = "存放的商品规格", required = "json")
    private List<DepotGoods> goodsList;

    @TableField(exist = false)
    @Property(value = "本次要移除的规格id")
    private List<String> removeNormsIds;

    @TableField(exist = false)
    @Property(value = "指定规格是否按提交列表整表替换")
    private Boolean replaceGoods;
}
