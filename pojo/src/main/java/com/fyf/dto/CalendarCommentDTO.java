package com.fyf.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CalendarCommentDTO {
    private Long id;

    private Long calendarId;

    private String comment;

    private Boolean isOwner;

    private LocalDateTime createTime;
}
