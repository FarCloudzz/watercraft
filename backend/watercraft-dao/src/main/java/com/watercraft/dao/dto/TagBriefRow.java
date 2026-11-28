package com.watercraft.dao.dto;

import lombok.Data;

/** 文章的标签简要信息（详情页展示用）。 */
@Data
public class TagBriefRow {

    private Long id;

    private String name;

    private String slug;
}
