package com.skyeye.depot.entity;

import com.skyeye.annotation.api.ApiModel;
import com.skyeye.annotation.api.ApiModelProperty;
import com.skyeye.common.entity.CommonInfo;
import com.skyeye.depot.classenum.DepotGoodsScopeType;
import lombok.Data;

import java.util.List;

/**
 * 仓库存放范围保存入参（不用 CommonPageInfo，避免强校验 page/limit）。
 * goodsList：新增规格 + 各规格本仓库安全库存；指定规格下也会用来更新已有行的 safetyTock。
 * removeNormsIds：仅指定规格时删除明细。
 */
@Data
@ApiModel("仓库存放范围保存入参")
public class DepotGoodsScopeSave extends CommonInfo {

    @ApiModelProperty(value = "仓库id", required = "required")
    private String depotId;

    @ApiModelProperty(value = "存放范围", enumClass = DepotGoodsScopeType.class, required = "required,num")
    private Integer scopeType;

    @ApiModelProperty(value = "商品规格及本仓库安全库存", required = "json")
    private List<DepotGoods> goodsList;

    @ApiModelProperty(value = "本次要移除的规格id", required = "json")
    private List<String> removeNormsIds;
}