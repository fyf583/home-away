package com.fyf.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Date;

@Data
public class CalendarDTO {
    private Long id;

    private Long userId;

    private String date;

    private String schedule;

    private Integer status;

    private LocalDateTime createTime;
}
