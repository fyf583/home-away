package com.fyf.dto;

import com.fyf.entity.PostCursor;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PostSelectDTO {
    private Integer categoryId;

    private Integer sortId;

    private Integer sequence;

    private String cursorValue;

    private Integer pageSize;
}
