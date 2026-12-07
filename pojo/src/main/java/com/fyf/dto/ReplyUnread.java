package com.fyf.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ReplyUnread {
    private Long id;

    private Long userId;

    private Long bottleId;

    private Integer isRead;
}
