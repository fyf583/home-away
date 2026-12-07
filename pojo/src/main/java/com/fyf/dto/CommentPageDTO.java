package com.fyf.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CommentPageDTO {
    private Long postId;

    private String cursorValue;

    private Integer cursorId;

    private Integer pageSize;
}
