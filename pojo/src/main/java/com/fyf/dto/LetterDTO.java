package com.fyf.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LetterDTO {
    private Long id;

    private Long userId;

    private Long beforeId;

    private Long relatedId;

    private String article;

    private String text;

    private Integer replyOrNot;

    private Long status;

    private LocalDateTime createTime;
}
