package com.fyf.enumeration;

import lombok.Getter;

@Getter
public enum ClientTypeEnum {
    PC_WEB(1,"PC网页端"),
    H5(2,"移动端H5"),
    ANDROID(3,"安卓APP"),
    IOS(4,"苹果APP"),
    MINI_APP(5,"微信小程序"),
    DESKTOP(6,"桌面客户端");

    private final Integer code;
    private final String desc;
    ClientTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ClientTypeEnum getByCode(Integer code) {
        if(code == null){
            return null;
        }
        for(ClientTypeEnum type:ClientTypeEnum.values()){
            if(type.getCode().equals(code)){
                return type;
            }
        }
        return null;
    }
}
