package com.fyf.enumeration;

import lombok.Getter;

@Getter
public enum SortTypeEnum {
    CREATE_TIME(1,"create_time"),
    LIKE_COUNT(2,"like_count");

    private final Integer code;
    private final String desc;
    SortTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static SortTypeEnum getByCode(Integer code) {
        if(code == null){
            return CREATE_TIME;
        }
        for(SortTypeEnum type:SortTypeEnum.values()){
            if(type.getCode().equals(code)){
                return type;
            }
        }
        return CREATE_TIME;
    }
}
