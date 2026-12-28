package com.peach.common.response;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证统一响应的状态与数据封装。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/9/9 18:55
 */
class ResponseTest {

    /**
     * 验证成功响应携带业务数据。
     */
    @Test
    void shouldCreateSuccessResponseWithData() {
        Response response = Response.success("ok-data");

        assertThat(response.getCode()).isEqualTo(StatusEnum.SUCCESS.getCode());
        assertThat(response.getMsg()).isEqualTo(StatusEnum.SUCCESS.getMessage());
        assertThat(response.getData()).isEqualTo("ok-data");
        assertThat(response.isSuccess()).isTrue();
    }

    /**
     * 验证由状态枚举生成失败响应。
     */
    @Test
    void shouldCreateFailResponseFromStatusEnum() {
        Response response = Response.fail(StatusEnum.TOO_MANY_REQUESTS);

        assertThat(response.getCode()).isEqualTo(StatusEnum.TOO_MANY_REQUESTS.getCode());
        assertThat(response.getMsg()).isEqualTo(StatusEnum.TOO_MANY_REQUESTS.getMessage());
        assertThat(response.isSuccess()).isFalse();
    }

    /**
     * 验证参数错误的响应契约。
     */
    @Test
    void shouldCreateParamErrorResponse() {
        Response response = Response.paramError("bad input");

        assertThat(response.getCode()).isEqualTo(StatusEnum.PARAM_ERROR.getCode());
        assertThat(response.getMsg()).isEqualTo("bad input");
        assertThat(response.isSuccess()).isFalse();
    }
}
