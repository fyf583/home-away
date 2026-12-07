package com.fyf.entity;

import com.fyf.annotation.AutoFill;
import com.fyf.enumeration.OperateType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Letter {
    private Long id;

    private Long userId;

    private Integer type;

    private Integer replyOrNot;

    private Long beforeId;

    private Long relatedId;

    private Long relatedUser;

    private Long receivedId;

    private String article;

    private Integer status;

    @AutoFill(value = OperateType.INSERT)
    private LocalDateTime createTime;

    @AutoFill(value = OperateType.UPDATE)
    private LocalDateTime receiveTime;

}
