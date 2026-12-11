package com.fast.system.model.dto.user;

import lombok.Data;

@Data
public class UpdatePwd {
    private String oldPassword;
    private String newPassword;
    private String confirmPassword;
}
