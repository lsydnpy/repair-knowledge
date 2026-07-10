package com.repair.common;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 分页查询请求参数
 */
@Data
@NoArgsConstructor
public class PageQuery {

    private long page = 1;
    private long size = 10;

    /** MyBatis-Plus 分页偏移量 */
    public long getOffset() {
        return Math.max(0, (page - 1) * size);
    }
}
