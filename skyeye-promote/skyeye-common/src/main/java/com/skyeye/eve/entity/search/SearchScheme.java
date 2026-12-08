/*******************************************************************************
 * Copyright 卫志强 QQ：598748873@qq.com Inc. All rights reserved. 开源地址：https://gitee.com/doc_wei01/skyeye
 ******************************************************************************/

package com.skyeye.eve.entity.search;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.skyeye.annotation.api.ApiModel;
import com.skyeye.annotation.api.ApiModelProperty;
import com.skyeye.annotation.api.Property;
import com.skyeye.common.entity.features.OperatorUserInfo;
import lombok.Data;

/**
 * @ClassName: SearchScheme
 * @Description: 用户保存的高级筛选方案，按用户、appId、接口 urlId 区分
 * @author: skyeye云系列--卫志强
 * @date: 2026/12/8
 * @Copyright: 2026 https://gitee.com/doc_wei01/skyeye Inc. All rights reserved.
 * 注意：本内容仅限购买后使用.禁止私自外泄以及用于其他的商业目的
 */
@Data
@TableName(value = "sys_search_scheme")
@ApiModel("用户高级筛选方案")
public class SearchScheme extends OperatorUserInfo {

    @TableId("id")
    @ApiModelProperty(value = "主键id。为空时新增，不为空时编辑")
    private String id;

    @TableField("user_id")
    @Property(value = "用户id")
    private String userId;

    @TableField("tenant_id")
    @Property(value = "租户id")
    private String tenantId;

    @TableField("app_id")
    @ApiModelProperty(value = "APPID", required = "required")
    private String appId;

    @TableField("url_id")
    @ApiModelProperty(value = "接口对应的url的id", required = "required")
    private String urlId;

    @TableField("page_key")
    @ApiModelProperty(value = "同一接口多张表时的区分键")
    private String pageKey;

    @TableField("params_config")
    @ApiModelProperty(value = "筛选方案JSON，包含 schemes 与 lastFilters", required = "required")
    private String paramsConfig;

}
