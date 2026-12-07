package com.fyf.enumeration;

import lombok.Getter;

@Getter
public enum LetterTypeEnum {
    ORIGINATE(1,"初始信"),
    REPLY(2,"回复信");

    private Integer code;
    private String desc;
    LetterTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static LetterTypeEnum getByCode(Integer code) {
        if(code == null){
            return null;
        }
        for(LetterTypeEnum type:LetterTypeEnum.values()){
            if(type.getCode().equals(code)){
                return type;
            }
        }
        return null;
    }
}
