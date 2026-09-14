package com.trae.pinguan.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "登录请求")
public class LoginWithPasswordRequest {
    
    @NotBlank(message = "手机号不能为空")
    @Schema(description = "手机号", example = "13800138000", required = true)
    private String phone;
    
    @NotBlank(message = "密码不能为空")
    @Schema(description = "密码", example = "password123", required = true)
    private String password;

    @NotBlank(message = "请输入验证码")
    @Schema(description = "图形验证码", example = "AB3K", required = true)
    private String captchaCode;

    @NotBlank(message = "验证码已过期，请刷新")
    @Schema(description = "图形验证码标识")
    private String captchaKey;
}
