package com.fyf.enumeration;

import lombok.Getter;

@Getter
public enum LikeStatusEnum {
    LIKE(1,"已点赞"),
    CANCEL(0,"已取消");

    private Integer code;
    private String desc;
    LikeStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static LikeStatusEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (LikeStatusEnum type : LikeStatusEnum.values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        return null;
    }
}
