package com.skyeye.rest.erp.piecework.rest;

import com.skyeye.common.client.ClientConfiguration;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

@FeignClient(value = "${webroot.skyeye-erp}", configuration = ClientConfiguration.class)
public interface IPieceworkSystemRest {

    /**
     * 按员工与月份区间查询计件（绩效取分）
     * <p>与其它 ERP Feign 一致走 RequestBody Map，才能进 Skyeye InputObject.params；
     * 用 RequestParam 时 startMonth 等易丢，触发「参数: startMonth不能为空」。
     */
    @PostMapping("/queryPieceworkByStaffAndMonths")
    String queryPieceworkByStaffAndMonths(@RequestBody Map<String, Object> params);
}
