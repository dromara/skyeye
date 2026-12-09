package com.skyeye.depot.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skyeye.annotation.api.ApiModel;
import com.skyeye.annotation.api.ApiModelProperty;
import com.skyeye.annotation.api.Property;
import com.skyeye.annotation.unique.UniqueField;
import com.skyeye.common.entity.CommonInfo;
import com.skyeye.material.entity.Material;
import com.skyeye.material.entity.MaterialNorms;
import lombok.Data;

/**
 * 仓库存放的商品规格。同一仓库同一规格只一行。
 * <p>
 * 指定规格：行表示「这个仓库存放该规格」。
 * 全部商品：范围由 scope 表决定；本表行可只作为「本仓库安全库存覆盖」存在。
 * safetyTock 为空时查询侧回落商品规格 safety_tock；库存预警/余额按仓库时优先用本字段。
 * materialMation、normsMation 只用于回显，不入库。
 */
@Data
@UniqueField({"depotId", "normsId"})
@TableName(value = "erp_depot_goods", autoResultMap = true)
@ApiModel("仓库存放的商品规格")
public class DepotGoods extends CommonInfo {

    @TableId("id")
    @ApiModelProperty(value = "主键id。为空时新增，不为空时编辑")
    private String id;

    @TableField(value = "depot_id")
    @ApiModelProperty(value = "仓库id")
    private String depotId;

    @TableField(value = "material_id")
    @ApiModelProperty(value = "商品id", required = "required")
    private String materialId;

    @TableField(exist = false)
    @Property(value = "商品信息")
    private Material materialMation;

    @TableField(value = "norms_id")
    @ApiModelProperty(value = "规格id", required = "required")
    private String normsId;

    @TableField(value = "safety_tock")
    @ApiModelProperty(value = "本仓库安全库存。空则回显商品规格安全库存")
    private String safetyTock;

    @TableField(exist = false)
    @Property(value = "规格信息")
    private MaterialNorms normsMation;
}
