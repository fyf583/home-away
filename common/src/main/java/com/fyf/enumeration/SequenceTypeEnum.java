package com.fyf.enumeration;

import lombok.Getter;

@Getter
public enum SequenceTypeEnum {
    ASC(1,"asc"),
    DESC(0,"desc");

    private final Integer code;
    private final String desc;
    SequenceTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static SequenceTypeEnum getByCode(Integer code) {
        if(code == null){
            return ASC;
        }
        for(SequenceTypeEnum type: SequenceTypeEnum.values()){
            if(type.getCode().equals(code)){
                return type;
            }
        }
        return ASC;
    }
}
