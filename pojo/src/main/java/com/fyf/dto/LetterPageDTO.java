package com.fyf.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LetterPageDTO {
    private Integer pageSize;

    private String cursorValue;

    private Long cursorId;
}
