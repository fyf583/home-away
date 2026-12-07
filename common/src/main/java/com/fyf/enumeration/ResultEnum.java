package com.fyf.enumeration;

import lombok.Getter;

@Getter
public enum ResultEnum {
    SUCCESS(200,"操作成功"),
    FAIL(500,"服务器异常"),
    PARAM_ERROR(400,"参数校验失败"),
    LOGIN_ERROR(401,"账号或密码错误"),
    CAPTCHA_ERROR(400,"验证码错误"),
    TOKEN_EXPIRE(401,"登录失效，请重新登录");

    private final Integer code;
    private final String msg;
    ResultEnum(Integer code, String msg) {
        this.code = code;
        this.msg = msg;
    }
}
