package com.peach.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 单个成员工作联系方式的受控明文读取命令。
 * @Author Mr Shu
 * @Version 1.0.0
 * @CreateTime 2026/12/1 21:10
 */
@Data
@Schema(description = "工作联系方式受控查看")
public class MemberRevealDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 6989519626864317207L;
    @Schema(description = "成员ID")
    @NotBlank(message = "Member ID is required")
    @Size(max = 32, message = "Member ID is too long")
    private String memberId;
    @Schema(description = "允许的注册字段编码")
    @Size(min = 1, max = 2, message = "Select one or two registered fields")
    private List<String> fieldCodes;
    @Schema(description = "受控业务理由或工单编码")
    @NotBlank(message = "Reason code is required")
    @Pattern(regexp = "[A-Za-z0-9_.:-]{1,100}", message = "Invalid reason code")
    private String reasonCode;
}
