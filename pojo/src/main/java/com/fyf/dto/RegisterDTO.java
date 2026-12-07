package com.fyf.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegisterDTO {

    private String username;

    private String password;

    private String confirmPassword;

    private String phone;

    private String nickname;

    // 头像地址
    private String avatar;

    private String captcha;

    private String captchaKey;

}
