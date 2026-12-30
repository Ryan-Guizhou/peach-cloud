package com.peach.satoken.config;

import com.peach.common.constant.PubCommonConst;
import com.peach.common.constant.AuthApiConstant;
import com.peach.common.constant.GeneratorApiConstant;
import com.peach.common.constant.MessageApiConstant;
import com.peach.common.constant.MonitorApiConstant;
import com.peach.common.constant.ServicePathConstant;
import com.peach.common.constant.SettingApiConstant;

import com.peach.satoken.security.SatokenEndpointRule;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Arrays;
import java.util.List;

/**
 * 用户上下文配置属性。
 * 该配置只作用于引入 peach-satoken-starter 的 Servlet 业务服务。
 * 公开端点跳过用户上下文过滤器和通用 Same-Token 拦截器；专用内部接口仍可显式校验服务凭证。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/10/10 15:30
 */
@Data
@ConfigurationProperties(prefix = "peach.satoken.user-context")
public class UserContextProperties {

    /**
     * 是否启用当前用户上下文恢复过滤器。
     */
    private boolean enabled = true;

    /**
     * 业务服务侧公开端点列表。
     *
     * <p>命中该列表的请求允许未登录访问，并跳过 Same-Token 校验。网关路径被
     * StripPrefix 后进入业务服务，因此这里应配置业务服务真实 Servlet 路径。</p>
     */
    private List<SatokenEndpointRule> publicEndpoints = Arrays.asList(
            SatokenEndpointRule.of(PubCommonConst.REQUEST_GET, SettingApiConstant.RUNTIME_PREFIX + SettingApiConstant.FRONTEND),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_GET, SettingApiConstant.RUNTIME_PREFIX + SettingApiConstant.VERSION),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_OPTIONS, ServicePathConstant.ALL_PATHS),
            SatokenEndpointRule.any(AuthApiConstant.LOGIN),
            SatokenEndpointRule.any(AuthApiConstant.LOGOUT),
            SatokenEndpointRule.any(AuthApiConstant.GET_CAPTCHA),
            SatokenEndpointRule.any(AuthApiConstant.CHECK_CAPTCHA),
            SatokenEndpointRule.any(AuthApiConstant.INIT),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_POST, AuthApiConstant.ROOT + AuthApiConstant.LOGIN),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_POST, AuthApiConstant.ROOT + AuthApiConstant.LOGOUT),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_POST, AuthApiConstant.ROOT + AuthApiConstant.FORGET),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_POST, AuthApiConstant.ROOT + AuthApiConstant.RESET),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_POST, AuthApiConstant.ROOT + AuthApiConstant.GET_CAPTCHA),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_POST, AuthApiConstant.ROOT + AuthApiConstant.CHECK_CAPTCHA),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_POST, AuthApiConstant.ROOT + AuthApiConstant.INIT),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_GET, AuthApiConstant.ROOT + AuthApiConstant.RSA_PUBLIC_KEY),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_GET, SettingApiConstant.EXTERNAL_PREFIX + SettingApiConstant.VALUE_SET_SEGMENT + SettingApiConstant.ITEM_LIST + ServicePathConstant.ALL_PATHS),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_GET, SettingApiConstant.EXTERNAL_PREFIX + SettingApiConstant.RUNTIME_SEGMENT + SettingApiConstant.VERSION),
            SatokenEndpointRule.any(ServicePathConstant.KNIFE4J_DOC),
            SatokenEndpointRule.any(ServicePathConstant.SWAGGER_RESOURCES),
            SatokenEndpointRule.any(ServicePathConstant.SWAGGER_RESOURCES + ServicePathConstant.ALL_PATHS),
            SatokenEndpointRule.any(ServicePathConstant.WEBJARS),
            SatokenEndpointRule.any(ServicePathConstant.WEBJARS + ServicePathConstant.ALL_PATHS),
            SatokenEndpointRule.any(ServicePathConstant.OPEN_API_DOCS),
            SatokenEndpointRule.any(ServicePathConstant.OPEN_API_DOCS + ServicePathConstant.ALL_PATHS),
            SatokenEndpointRule.any(ServicePathConstant.SWAGGER_V2_DOCS),
            SatokenEndpointRule.any(ServicePathConstant.SWAGGER_V2_DOCS + ServicePathConstant.ALL_PATHS),
            SatokenEndpointRule.any(ServicePathConstant.ACTUATOR),
            SatokenEndpointRule.any(ServicePathConstant.ACTUATOR_PATHS),
            SatokenEndpointRule.any(ServicePathConstant.HEALTH),
            SatokenEndpointRule.any(ServicePathConstant.RELATIVE_HEALTH),
            SatokenEndpointRule.any(ServicePathConstant.SSE),
            SatokenEndpointRule.any(ServicePathConstant.SSE + ServicePathConstant.ALL_PATHS),
            SatokenEndpointRule.any(ServicePathConstant.FAVICON),
//            SatokenEndpointRule.of(PubCommonConst.REQUEST_POST, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.LOGIN),
//            SatokenEndpointRule.of(PubCommonConst.REQUEST_POST, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.LOGOUT),
//            SatokenEndpointRule.of(PubCommonConst.REQUEST_POST, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.FORGET),
//            SatokenEndpointRule.of(PubCommonConst.REQUEST_POST, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.RESET),
//            SatokenEndpointRule.of(PubCommonConst.REQUEST_POST, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.GET_CAPTCHA),
//            SatokenEndpointRule.of(PubCommonConst.REQUEST_POST, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.CHECK_CAPTCHA),
//            SatokenEndpointRule.of(PubCommonConst.REQUEST_POST, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.INIT),
//            SatokenEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.RSA_PUBLIC_KEY),
            SatokenEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.KNIFE4J_DOC),
            SatokenEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.SWAGGER_RESOURCES),
            SatokenEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.SWAGGER_RESOURCES + ServicePathConstant.ALL_PATHS),
            SatokenEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.WEBJARS),
            SatokenEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.WEBJARS + ServicePathConstant.ALL_PATHS),
            SatokenEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.OPEN_API_DOCS),
            SatokenEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.OPEN_API_DOCS + ServicePathConstant.ALL_PATHS),
            SatokenEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.SWAGGER_V2_DOCS),
            SatokenEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.SWAGGER_V2_DOCS + ServicePathConstant.ALL_PATHS),
            SatokenEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.ACTUATOR),
            SatokenEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.ACTUATOR_PATHS),
            SatokenEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.HEALTH),
            SatokenEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.SSE),
            SatokenEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.SSE + ServicePathConstant.ALL_PATHS),
            SatokenEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.FAVICON),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + ServicePathConstant.OPEN_API_DOCS),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.FILE_ROOT + ServicePathConstant.OPEN_API_DOCS),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + MessageApiConstant.ROOT + ServicePathConstant.OPEN_API_DOCS),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + SettingApiConstant.ROOT + ServicePathConstant.OPEN_API_DOCS),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + GeneratorApiConstant.ROOT + ServicePathConstant.OPEN_API_DOCS),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + MonitorApiConstant.ROOT + ServicePathConstant.OPEN_API_DOCS),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + MonitorApiConstant.ROOT + ServicePathConstant.ACTUATOR_PATHS),
            SatokenEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + MonitorApiConstant.ROOT + MonitorApiConstant.HEALTH)
    );

}
