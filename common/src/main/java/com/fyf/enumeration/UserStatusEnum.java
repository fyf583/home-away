package com.fyf.enumeration;

import lombok.Getter;

@Getter
public enum UserStatusEnum {
    LOCKED(0,"账号被锁定"),
    NORMAL(1,"账号正常");

    private final Integer code;
    private final String desc;
    UserStatusEnum(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static UserStatusEnum getByCode(Integer code) {
        if(code == null){
            return null;
        }
        for(UserStatusEnum type:UserStatusEnum.values()){
            if(type.getCode().equals(code)){
                return type;
            }
        }
        return null;
    }
}
