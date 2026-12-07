package com.fyf.entity;

import com.fyf.annotation.AutoFill;
import com.fyf.enumeration.OperateType;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Date;

@Data
public class Calendar {
    private Long id;

    private Long userId;

    private String date;

    private String schedule;

    private Integer status;

    private Integer version;

    @AutoFill(OperateType.INSERT)
    private LocalDateTime createTime;
}
