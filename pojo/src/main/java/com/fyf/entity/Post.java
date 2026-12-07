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
public class Post {

    private Long id;

    private Long userId;

    private String userName;

    private String title;

    private String content;

    private Integer status;

    private Integer categoryId;

    private Long likeCount;

    private Integer version;

    @AutoFill(value = OperateType.INSERT)
    private LocalDateTime createTime;

}
