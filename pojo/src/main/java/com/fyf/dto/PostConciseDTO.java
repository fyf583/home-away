package com.fyf.dto;

import com.fyf.annotation.AutoFill;
import com.fyf.enumeration.OperateType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PostConciseDTO {
    private Long id;

    private Long userId;

    private String userName;

    private String title;

    private String content;

    private Integer categoryId;

    private Boolean isLike;

    private Long likeCount;

    private LocalDateTime createTime;

}
