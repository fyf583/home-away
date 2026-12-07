package com.fyf.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommentVO {
    private Long id;

    private Long userId;

    private String userName;

    private String content;

    private LocalDateTime createTime;
}
