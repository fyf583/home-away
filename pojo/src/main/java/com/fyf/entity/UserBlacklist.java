package com.fyf.entity;

import com.fyf.annotation.AutoFill;
import com.fyf.enumeration.OperateType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserBlacklist {
    private Long id;

    private Long userId;

    private Long userBlack;

    private Integer status;

    @AutoFill(OperateType.INSERT)
    private LocalDateTime createTime;
}
