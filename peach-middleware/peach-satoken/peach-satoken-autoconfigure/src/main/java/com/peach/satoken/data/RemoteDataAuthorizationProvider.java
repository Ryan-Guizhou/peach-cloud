package com.peach.satoken.data;

import cn.dev33.satoken.same.SaSameUtil;
import cn.dev33.satoken.stp.StpUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peach.common.exception.BusinessException;
import com.peach.common.response.Response;
import org.springframework.core.env.Environment;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * 下游服务使用当前真实用户凭证请求权限编译；不可用或未知响应均失败关闭。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 20:00
 */
public class RemoteDataAuthorizationProvider implements DataAuthorizationProvider {

    private final Environment environment;

    private final ObjectMapper mapper;

    public RemoteDataAuthorizationProvider(Environment environment, ObjectMapper mapper) {
        this.environment = environment;
        this.mapper = mapper;
    }

    @Override
    public DataAuthorization authorize(String businessCode, String operationCode) {
        String token = StpUtil.getTokenValue();
        if (token == null || token.isBlank()) {
            throw new BusinessException("A delegated user session is required");
        }
        String endpoint = environment.getRequiredProperty("peach.security.authorization-url");
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        Response response = RestClient.builder().requestFactory(factory).build().post().uri(endpoint)
                .header(StpUtil.getTokenName(), token)
                .header(SaSameUtil.SAME_TOKEN, SaSameUtil.getToken())
                .body(Map.of("businessCode", businessCode, "operationCode", operationCode))
                .retrieve().body(Response.class);
        if (response == null || !response.isSuccess() || response.getData() == null) {
            throw new BusinessException("Data authorization unavailable");
        }
        DataAuthorization result = mapper.convertValue(response.getData(), DataAuthorization.class);
        if (!businessCode.equals(result.businessCode()) || !operationCode.equals(result.operationCode())
                || result.paths() == null || result.paths().isEmpty()) {
            throw new BusinessException("Data authorization denied");
        }
        return result;
    }
}
