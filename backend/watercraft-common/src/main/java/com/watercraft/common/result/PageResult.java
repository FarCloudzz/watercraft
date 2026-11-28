package com.watercraft.common.result;

import java.io.Serializable;
import java.util.List;

/**
 * 分页结果。
 *
 * <p>字段名固定为 {@code list} / {@code total}，与旧前端 {@code cutPageDataList()} 的解析逻辑保持一致，
 * 也方便以后接入任何表格组件。
 *
 * @param list  当前页数据
 * @param total 总记录数
 */
public record PageResult<T>(List<T> list, long total) implements Serializable {

    public static <T> PageResult<T> of(List<T> list, long total) {
        return new PageResult<>(list == null ? List.of() : list, total);
    }

    public static <T> PageResult<T> empty() {
        return new PageResult<>(List.of(), 0L);
    }
}
