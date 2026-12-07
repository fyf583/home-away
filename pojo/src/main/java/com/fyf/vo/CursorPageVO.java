package com.fyf.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 游标分页VO，用于下拉无限滚动
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CursorPageVO<T> {

    private List<T> list;

    private Object nextCursor;

    private Long nextCursorId;

    private Boolean hasMore;

}
