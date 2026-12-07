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
public class Comment {
    private Long id;

    private Long postId;

    private Long userId;

    private String content;

    private Integer status;

    private Long likeCount;

    @AutoFill(value = OperateType.INSERT)
    private LocalDateTime createTime;

}
