package com.fyf.enumeration;

import lombok.Getter;

@Getter
public enum CommentStatusEnum {
    SUBMIT(1,"已提交"),
    DELETE(2,"已删除");

    private final Integer code;
    private final String desc;
    CommentStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static CommentStatusEnum getByCode(Integer code) {
        if(code == null){
            return null;
        }
        for(CommentStatusEnum status:CommentStatusEnum.values()){
            if(status.getCode().equals(code)){
                return status;
            }
        }
        return null;
    }
}
