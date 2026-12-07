package com.fyf.enumeration;

import lombok.Getter;

@Getter
public enum LetterStatusEnum {
    SUBMIT(1,"已提交"),
    RECEIVE(2,"已接收"),
    DELETE(3,"已删除"),
    LOCKED(4,"被锁定"),
    EXPIRED(5,"已过期");

    private final Integer code;
    private final String desc;
    LetterStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static LetterStatusEnum getByCode(Integer code) {
        if(code == null){
            return null;
        }
        for(LetterStatusEnum status:LetterStatusEnum.values()){
            if(status.getCode().equals(code)){
                return status;
            }
        }
        return null;
    }
}
