package com.fyf.enumeration;

import lombok.Getter;
import lombok.Setter;

@Getter
public enum CalendarStatusEnum {
    PUBLIC(1,"public"),
    COMPLETE(2,"complete"),
    DELETED(3,"deleted");

    private final Integer code;
    private final String desc;
    CalendarStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static CalendarStatusEnum getByCode(Integer code) {
        if(code == null){
            return null;
        }
        for(CalendarStatusEnum type:CalendarStatusEnum.values()){
            if(type.getCode().equals(code)){
                return type;
            }
        }
        return null;
    }
}
