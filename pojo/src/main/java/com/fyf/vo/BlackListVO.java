package com.fyf.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BlackListVO {
    private Long id;

    private String userName;

    private String nickName;

    private LocalDateTime createTime;
}
