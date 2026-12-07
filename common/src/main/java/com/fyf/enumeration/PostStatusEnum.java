package com.fyf.enumeration;

import lombok.Getter;

@Getter
public enum PostStatusEnum {
    DRAFT(1,"草稿"),
    PUBLIC(2,"公开"),
    DELETE(3,"被删除");

    private final Integer code;
    private final String desc;
    PostStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static PostStatusEnum getByCode(Integer code) {
        if(code == null){
            return null;
        }
        for(PostStatusEnum status:PostStatusEnum.values()){
            if(status.getCode().equals(code)){
                return status;
            }
        }
        return null;
    }
}
