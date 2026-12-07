package com.fyf.vo;

import com.fyf.annotation.AutoFill;
import com.fyf.enumeration.OperateType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserVO {
    private String username;

    private String nickname;

    private String avatar;

    private Long letterCount;

    private Long postCount;

    private Long calendarCount;

    private LocalDateTime createTime;

}
