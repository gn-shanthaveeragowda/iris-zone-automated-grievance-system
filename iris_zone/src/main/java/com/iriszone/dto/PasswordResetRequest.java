package com.iriszone.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PasswordResetRequest {
    @NotBlank(message = "{admin.recovery.required}")
    private String recoveryCode;

    @NotBlank(message = "{admin.password.required}")
    @Size(min = 8, message = "{validation.password.min8}")
    private String newPassword;

    @NotBlank(message = "{admin.password.confirmRequired}")
    private String confirmPassword;
}
