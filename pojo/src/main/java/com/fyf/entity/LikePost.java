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
public class LikePost {
    Long id;

    Long userId;

    Long postId;

    Integer status;

    @AutoFill(value = OperateType.INSERT)
    LocalDateTime createTime;
}
