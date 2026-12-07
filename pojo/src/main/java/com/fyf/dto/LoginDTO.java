package com.fyf.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginDTO {

    private String username;

    private String password;

    private String captcha;

    private String captchaKey;

    private String rememberMe;

    private Integer clientType;
}
