package com.watercraft.dao.dto;

import lombok.Data;

/** 标签 + 引用它的文章数（标签云用）。 */
@Data
public class TagWithCountRow {

    private Long id;

    private String name;

    private String slug;

    /** 引用该标签且未删除的文章数量 */
    private Integer articleCount;
}
