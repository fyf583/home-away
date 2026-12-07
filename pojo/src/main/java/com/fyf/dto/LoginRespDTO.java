package com.fyf.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoginRespDTO {

    private String token;

    private String refreshToken;

    private Long expireTime;

    private Long userId;

    private String nickname;

    // 头像地址
    private String avatar;

    private String username;
}
