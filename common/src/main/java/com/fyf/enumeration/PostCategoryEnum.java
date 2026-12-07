package com.fyf.enumeration;

import lombok.Getter;

@Getter
public enum PostCategoryEnum {
    ALL(0,"全部"),
    CREATE(1,"脑洞创作"),
    CHAT(2,"日常闲聊"),
    HELP(3,"求助"),
    LIFE(4,"生活碎片"),
    GAME(5,"游戏"),
    COSPLAY(6,"角色扮演"),
    OTHER(7,"其它");

    private final Integer code;
    private final String desc;
    PostCategoryEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static PostCategoryEnum getByCode(Integer code) {
        if(code == null){
            return null;
        }
        for(PostCategoryEnum status:PostCategoryEnum.values()){
            if(status.getCode().equals(code)){
                return status;
            }
        }
        return null;
    }

}
