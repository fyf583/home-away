package com.fyf.enumeration;

import lombok.Getter;

@Getter
public enum ReplyOrNotEnum {
    YES(1,"可回复"),
    NO(0,"不可回复");

    private Integer code;
    private String desc;
    ReplyOrNotEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ReplyOrNotEnum getByCode(Integer code) {
        if(code == null){
            return null;
        }
        for(ReplyOrNotEnum status:ReplyOrNotEnum.values()){
            if(status.getCode().equals(code)){
                return status;
            }
        }
        return null;
    }
}
