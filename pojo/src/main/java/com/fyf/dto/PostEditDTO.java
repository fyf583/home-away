package com.fyf.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PostEditDTO {
    private Long postId;

    private String title;

    private String content;

    private Integer categoryId;
}
