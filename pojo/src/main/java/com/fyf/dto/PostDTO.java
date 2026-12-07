package com.fyf.dto;

import com.fyf.annotation.AutoFill;
import com.fyf.enumeration.OperateType;
import com.fyf.vo.CommentVO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PostDTO {
    private Long id;

    private Long userId;

    private String userName;

    private String title;

    private String content;

    private Integer categoryId;

    private Long likeCount;

    private Boolean isLike;

    private Boolean isAuthor;

    @AutoFill(value = OperateType.INSERT)
    private LocalDateTime createTime;
}
