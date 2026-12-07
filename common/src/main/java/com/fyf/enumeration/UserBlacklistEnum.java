package com.fyf.enumeration;

import lombok.Getter;

@Getter
public enum UserBlacklistEnum {
    BLACK(1,"已拉黑"),
    UNLOCK(2,"解除拉黑");

    private final Integer code;
    private final String desc;
    UserBlacklistEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static UserBlacklistEnum getByCode(Integer code) {
        if(code == null){
            return null;
        }
        for(UserBlacklistEnum status:UserBlacklistEnum.values()){
            if(status.getCode().equals(code)){
                return status;
            }
        }
        return null;
    }
}
