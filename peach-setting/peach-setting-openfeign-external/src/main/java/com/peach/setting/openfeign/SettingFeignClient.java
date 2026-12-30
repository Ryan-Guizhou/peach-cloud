package com.peach.setting.openfeign;

import com.peach.common.constant.SettingApiConstant;
import com.peach.common.constant.ServiceContextConstant;
import com.peach.common.constant.ServiceNameConstant;
import com.peach.common.response.Response;
import com.peach.setting.openfeign.fallback.SettingFeignClientFallbackFactory;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * setting 服务 Feign 客户端定义。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/2/9 15:01
 */
@FeignClient(
   contextId = ServiceContextConstant.SETTING_SERVICE_CONTEXT,
   name = ServiceNameConstant.SETTING_SERVICE,
   path = SettingApiConstant.EXTERNAL_PREFIX,
   fallbackFactory = SettingFeignClientFallbackFactory.class
)
public interface SettingFeignClient {

    /**
     * 根据值集编码获取可用明细。
     *
     * @param valueSetCode 值集编码
     * @return 值集项查询响应
     */
    @GetMapping(SettingApiConstant.VALUE_SET_SEGMENT + SettingApiConstant.ITEM_LIST_VALUE_SET_CODE)
    Response listValueSetItems(@PathVariable("valueSetCode") String valueSetCode);

    /**
     * 读取当前平台配置版本，供调用方按版本隔离本地缓存。
     *
     * @return 已提交的配置版本
     */
    @GetMapping(SettingApiConstant.RUNTIME_SEGMENT + SettingApiConstant.VERSION)
    Response version();
}
