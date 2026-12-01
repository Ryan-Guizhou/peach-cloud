package com.peach.common.response;

import java.io.Serial;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.peach.common.util.StringUtil;
import io.swagger.v3.oas.annotations.media.Schema;


import java.io.Serializable;

/**
 * Response相关类。
 *
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2025/12/11 9:45
 */
public class Response implements Serializable {

    @Serial
    private static final long serialVersionUID = 5869923247678244325L;

    @Schema(description = "状态码")
    private String code;

    @Schema(description = "操作信息")
    private String msg;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "返回数据")
    private transient Object data;

    public String getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }

    public Object getData() {
        return data;
    }

    public void setData(Object data) {
        this.data = data;
    }

    public Response() {
        super();
    }

    public Response setCode(String code) {
        this.code = code;
        return this;
    }

    public Response setMsg(String msg) {
        this.msg = msg;
        return this;
    }

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public boolean isSuccess() {
        return this.code.startsWith("2");
    }

    public static Response success() {
        return new SuccessResponse();
    }

    public static Response success(Object data) {
        return new SuccessResponse(data);
    }

    public static Response fail() {
        return new FailResponse();
    }
    public static Response fail(String msg) {
        return new FailResponse(msg);
    }

    public static Response fail(StatusEnum statusEnum) {
        return new FailResponse(statusEnum);
    }

    public static Response paramError() {
        return new FailResponse(StatusEnum.PARAM_ERROR);
    }

    public static Response paramError(String msg) {
        return new FailResponse(StatusEnum.PARAM_ERROR.getCode(), msg);
    }


    public static Response businessResponse() {
        return new BusinessFailResponse();
    }

    public static Response businessResponse(String msg) {
        return new BusinessFailResponse(StatusEnum.BUSINESS_FAIL_CODE.getCode(), msg);
    }

    public static Response businessResponse(String code, String msg) {
        return new BusinessFailResponse(code, msg);
    }

    public static Response commonResponse(boolean status) {
        return commonResponse(status, null, null);
    }

    public static Response commonResponse(boolean status, String msg) {
        return commonResponse(status, msg, null);
    }

    /**
     * 按成功或失败创建响应，再写入非空提示和数据。
     *
     * @param status 为 true 时表示成功
     * @param msg 提示消息
     * @param data 响应数据
     * @return 处理结果
     */
    public static Response commonResponse(boolean status, String msg, Object data) {
        Response res = Response.success();
        if (!status) {
            res = Response.fail();
        }

        if (StringUtil.isNotEmpty(msg)) {
            res.setMsg(msg);
        }

        if (null != data) {
            res.setData(data);
        }

        return res;
    }


    /**
     * 成功响应，默认写入成功状态码和提示。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2025/12/11 9:45
     */
    public static class SuccessResponse extends Response implements Serializable{

        @Serial
        private static final long serialVersionUID = -3121389056547111758L;

        /**
         * 创建成功响应，并写入成功状态码和提示。
         */
        public SuccessResponse() {
            super();
            this.setCode(StatusEnum.SUCCESS.getCode());
            this.setMsg(StatusEnum.SUCCESS.getMessage());
        }

        /**
         * 创建成功响应，写入成功状态码、提示和数据。
         *
         * @param data 响应数据
         */
        public SuccessResponse(Object data) {
            super();
            this.setCode(StatusEnum.SUCCESS.getCode());
            this.setMsg(StatusEnum.SUCCESS.getMessage());
            this.setData(data);
        }
    }

    /**
     * 业务失败响应，可指定状态码和提示。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2025/12/11 9:45
     */
    public static class BusinessFailResponse extends Response implements Serializable{


        @Serial
        private static final long serialVersionUID = 5018037661408963348L;

        /**
         * 创建业务失败响应，并写入默认业务失败状态。
         */
        public BusinessFailResponse() {
            super();
            this.setCode(StatusEnum.BUSINESS_FAIL_CODE.getCode());
            this.setMsg(StatusEnum.BUSINESS_FAIL_CODE.getMessage());
        }

        /**
         * 创建业务失败响应，状态码使用通用失败码，提示使用传入消息。
         *
         * @param msg 提示消息
         */
        public BusinessFailResponse(String msg) {
            super();
            this.setCode(StatusEnum.FAIL.getCode());
            this.setMsg(msg);
        }

        /**
         * 创建业务失败响应，并写入指定状态码和提示。
         *
         * @param code 状态码
         * @param msg 提示消息
         */
        public BusinessFailResponse(String code, String msg) {
            super();
            this.setCode(code);
            this.setMsg(msg);
        }
    }

    /**
     * 失败响应，可按状态枚举或状态码构造。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2025/12/11 9:45
     */
    public static class FailResponse extends Response implements Serializable{

        @Serial
        private static final long serialVersionUID = 4788855368908558299L;

        /**
         * 创建失败响应，并写入通用失败状态。
         */
        public FailResponse() {
            super();
            this.setCode(StatusEnum.FAIL.getCode());
            this.setMsg(StatusEnum.FAIL.getMessage());
        }

        /**
         * 创建失败响应，状态码使用通用失败码，提示使用传入消息。
         *
         * @param msg 提示消息
         */
        public FailResponse(String msg) {
            super();
            this.setCode(StatusEnum.FAIL.getCode());
            this.setMsg(msg);
        }

        /**
         * 按状态枚举创建失败响应。
         *
         * @param statusEnum 状态枚举
         */
        public FailResponse(StatusEnum statusEnum) {
            super();
            this.setCode(statusEnum.getCode());
            this.setMsg(statusEnum.getMessage());
        }

        /**
         * 创建失败响应，并写入指定状态码和提示。
         *
         * @param code 状态码
         * @param msg 提示消息
         */
        public FailResponse(String code, String msg) {
            super();
            this.setCode(code);
            this.setMsg(msg);
        }

    }

    /**
     * 按给定状态码和提示组装的响应。
     *
     * @Author Mr Shu
     * @Version 1.0.0
     * @CreateTime 2025/12/11 9:45
     */
    public static class CommonResponse extends Response implements Serializable{

        @Serial
        private static final long serialVersionUID = -8754287856822940252L;

        /**
         * 按状态枚举创建响应。
         *
         * @param statusEnum 状态枚举
         */
        public CommonResponse(StatusEnum statusEnum) {
            super();
            this.setCode(statusEnum.getCode());
            this.setMsg(statusEnum.getMessage());
            this.setData(null);
        }

        /**
         * 按状态枚举创建响应，并用传入提示覆盖默认消息。
         *
         * @param statusEnum 状态枚举
         * @param msg 提示消息
         */
        public CommonResponse(StatusEnum statusEnum,String msg) {
            super();
            this.setCode(statusEnum.getCode());
            this.setMsg(statusEnum.getMessage()+":"+msg);
            this.setData(null);
        }

        /**
         * 按指定状态码和提示创建响应。
         *
         * @param code 状态码
         * @param msg 提示消息
         */
        public CommonResponse(String code,String msg) {
            super();
            this.setCode(code);
            this.setMsg(msg);
            this.setData(null);
        }

    }



}
