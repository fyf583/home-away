package com.fyf.entity;

import lombok.Data;

@Data
public class PostCursor {
    // 主排序字段值：点赞数 / 创建时间
    private Object mainVal;
    // 辅助唯一排序：帖子id，用来打破等值
    private Long postId;

    private Integer sortId;

    private Integer sequence;
}