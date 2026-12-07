package com.fyf.enumeration;

import lombok.Getter;

@Getter
public enum ScheduleStatusEnum {
    SUBMIT(1,"已提交"),
    DELETE(2,"已删除");

    private final Integer code;
    private final String desc;
    ScheduleStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ScheduleStatusEnum getByCode(Integer code) {
        if(code == null){
            return null;
        }
        for(ScheduleStatusEnum type:ScheduleStatusEnum.values()){
            if(type.getCode().equals(code)){
                return type;
            }
        }
        return null;
    }
}
