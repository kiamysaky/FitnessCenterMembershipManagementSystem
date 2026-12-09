package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fitness.common.api.PageResult;
import com.fitness.dto.PageRequest;
import java.util.List;
import java.util.function.Function;

/** 使用 SQLite 分页，避免将整个台账加载到内存。 */
final class PageQueries {
    private PageQueries() {
    }

    static <E, V> PageResult<V> fetch(BaseMapper<E> mapper, LambdaQueryWrapper<E> query,
                                      PageRequest page, Function<E, V> toView) {
        long total = mapper.selectCount(query);
        long offset = (long) (page.getPageNum() - 1) * page.getPageSize();
        List<V> records = offset >= total ? List.of()
                : mapper.selectList(query.last("LIMIT " + page.getPageSize() + " OFFSET " + offset))
                        .stream().map(toView).toList();
        return new PageResult<>(records, total, page.getPageNum(), page.getPageSize());
    }
}
