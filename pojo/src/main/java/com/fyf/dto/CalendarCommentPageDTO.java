package com.fyf.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CalendarCommentPageDTO {
    private String cursorValue;

    private Long cursorId;

    private Integer pageSize;
}
