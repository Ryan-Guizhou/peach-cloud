package com.peach.gateway.core.config;

import com.peach.common.constant.PubCommonConst;
import com.peach.common.constant.AuthApiConstant;
import com.peach.common.constant.GeneratorApiConstant;
import com.peach.common.constant.MessageApiConstant;
import com.peach.common.constant.MonitorApiConstant;
import com.peach.common.constant.ServicePathConstant;
import com.peach.common.constant.SettingApiConstant;

import com.peach.gateway.core.security.GatewaySecurityEndpointRule;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Arrays;
import java.util.List;

/**
 * 网关Sa令牌配置属性。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/8/11 14:45
 */
@Data
@ConfigurationProperties(prefix = "peach.gateway.satoken")
public class GatewaySaTokenProperties {

    /**
     * 是否启用网关认证和网关 Sa-Token 定制能力。
     */
    private boolean enabled = true;

    /**
     * 是否为下游服务调用注入 Sa-Token Same-Token 凭证。
     */
    private boolean injectSameToken = true;

    /**
     * 是否覆盖 Sa-Token token 生成策略。
     */
    private boolean tokenStrategyEnabled = true;

    /**
     * 是否记录公开端点放行日志。
     */
    private boolean logPath = true;

    /**
     * 是否启用网关 API 资源权限校验。
     */
    private boolean apiPermissionEnabled = true;

    /**
     * 网关认证和风控需要跳过的公开端点列表。
     */
    private List<GatewaySecurityEndpointRule> publicEndpoints = Arrays.asList(
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + SettingApiConstant.RUNTIME_PREFIX + SettingApiConstant.FRONTEND),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + SettingApiConstant.RUNTIME_PREFIX + SettingApiConstant.VERSION),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_OPTIONS, ServicePathConstant.ALL_PATHS),
            GatewaySecurityEndpointRule.any(AuthApiConstant.LOGIN),
            GatewaySecurityEndpointRule.any(AuthApiConstant.LOGOUT),
            GatewaySecurityEndpointRule.any(AuthApiConstant.GET_CAPTCHA),
            GatewaySecurityEndpointRule.any(AuthApiConstant.CHECK_CAPTCHA),
            GatewaySecurityEndpointRule.any(AuthApiConstant.INIT),
            GatewaySecurityEndpointRule.any(ServicePathConstant.KNIFE4J_DOC),
            GatewaySecurityEndpointRule.any(ServicePathConstant.SWAGGER_RESOURCES),
            GatewaySecurityEndpointRule.any(ServicePathConstant.SWAGGER_RESOURCES + ServicePathConstant.ALL_PATHS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.WEBJARS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.WEBJARS + ServicePathConstant.ALL_PATHS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.OPEN_API_DOCS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.OPEN_API_DOCS + ServicePathConstant.ALL_PATHS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.SWAGGER_V2_DOCS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.SWAGGER_V2_DOCS + ServicePathConstant.ALL_PATHS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.ACTUATOR),
            GatewaySecurityEndpointRule.any(ServicePathConstant.ACTUATOR_PATHS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.HEALTH),
            GatewaySecurityEndpointRule.any(ServicePathConstant.RELATIVE_HEALTH),
            GatewaySecurityEndpointRule.any(ServicePathConstant.SSE),
            GatewaySecurityEndpointRule.any(ServicePathConstant.SSE + ServicePathConstant.ALL_PATHS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.FAVICON),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_POST, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.LOGIN),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_POST, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.LOGOUT),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_POST, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.FORGET),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_POST, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.RESET),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_POST, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.GET_CAPTCHA),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_POST, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.CHECK_CAPTCHA),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_POST, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.INIT),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + AuthApiConstant.RSA_PUBLIC_KEY),
            GatewaySecurityEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.KNIFE4J_DOC),
            GatewaySecurityEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.SWAGGER_RESOURCES),
            GatewaySecurityEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.SWAGGER_RESOURCES + ServicePathConstant.ALL_PATHS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.WEBJARS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.WEBJARS + ServicePathConstant.ALL_PATHS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.OPEN_API_DOCS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.OPEN_API_DOCS + ServicePathConstant.ALL_PATHS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.SWAGGER_V2_DOCS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.SWAGGER_V2_DOCS + ServicePathConstant.ALL_PATHS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.ACTUATOR),
            GatewaySecurityEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.ACTUATOR_PATHS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.HEALTH),
            GatewaySecurityEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.SSE),
            GatewaySecurityEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.SSE + ServicePathConstant.ALL_PATHS),
            GatewaySecurityEndpointRule.any(ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.FAVICON),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + AuthApiConstant.ROOT + ServicePathConstant.OPEN_API_DOCS),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + ServicePathConstant.FILE_ROOT + ServicePathConstant.OPEN_API_DOCS),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + MessageApiConstant.ROOT + ServicePathConstant.OPEN_API_DOCS),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + SettingApiConstant.ROOT + ServicePathConstant.OPEN_API_DOCS),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + GeneratorApiConstant.ROOT + ServicePathConstant.OPEN_API_DOCS),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + MonitorApiConstant.ROOT + ServicePathConstant.OPEN_API_DOCS),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + MonitorApiConstant.ROOT + ServicePathConstant.ACTUATOR_PATHS),
            GatewaySecurityEndpointRule.of(PubCommonConst.REQUEST_GET, ServicePathConstant.GATEWAY_PREFIX + MonitorApiConstant.ROOT + MonitorApiConstant.HEALTH)
    );
}
