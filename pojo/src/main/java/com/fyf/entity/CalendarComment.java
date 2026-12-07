package com.fyf.entity;

import com.fyf.annotation.AutoFill;
import com.fyf.enumeration.OperateType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CalendarComment {
    private Long id;

    private Long calendarId;

    private Long userId;

    private String comment;

    private Integer status;

    @AutoFill(value = OperateType.INSERT)
    private LocalDateTime createTime;
}
