/*******************************************************************************
 * Copyright 卫志强 QQ：598748873@qq.com Inc. All rights reserved. 开源地址：https://gitee.com/doc_wei01/skyeye
 ******************************************************************************/

package com.skyeye.depot.dao;

import com.skyeye.annotation.tenant.IgnoreTenant;
import com.skyeye.depot.entity.Depot;
import com.skyeye.eve.dao.SkyeyeBaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * @ClassName: ErpDepotDao
 * @Description: 仓库信息数据层
 * @author: skyeye云系列--卫志强
 * @date: 2019/9/14 10:45
 * @Copyright: 2021 https://gitee.com/doc_wei01/skyeye Inc. All rights reserved.
 * 注意：本内容仅限购买后使用.禁止私自外泄以及用于其他的商业目的
 */
public interface ErpDepotDao extends SkyeyeBaseMapper<Depot> {

    /**
     * 本月出入库数量汇总（按 type 分组）
     */
    @IgnoreTenant
    List<Map<String, Object>> queryMonthPutOutQty(@Param("depotId") String depotId,
                                                  @Param("passState") String passState,
                                                  @Param("putType") Integer putType,
                                                  @Param("outType") Integer outType,
                                                  @Param("tenantId") String tenantId);

    /**
     * 近 N 天出入库按日趋势
     */
    @IgnoreTenant
    List<Map<String, Object>> queryRecentPutOutTrend(@Param("depotId") String depotId,
                                                     @Param("passState") String passState,
                                                     @Param("putType") Integer putType,
                                                     @Param("outType") Integer outType,
                                                     @Param("days") Integer days,
                                                     @Param("tenantId") String tenantId);

    /**
     * 本月盘点子单按状态计数
     */
    @IgnoreTenant
    List<Map<String, Object>> queryMonthInventoryStateCount(@Param("depotId") String depotId,
                                                            @Param("tenantId") String tenantId);

}
