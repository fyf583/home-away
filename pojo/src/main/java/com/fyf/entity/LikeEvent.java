package com.fyf.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class LikeEvent implements Serializable {
    private Long userId;
    private Long postId;
    private LocalDateTime createTime;
    /**
     * 1:点赞(插入post_like)
     * 0:取消点赞(删除post_like)
     */
    private Integer operateType;
}
