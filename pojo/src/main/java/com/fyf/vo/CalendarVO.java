package com.fyf.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CalendarVO {
    private Long id;

    private String date;

    private String schedule;

    private Integer status;

    private Long commentCount;

    private Boolean isOwner;
}
