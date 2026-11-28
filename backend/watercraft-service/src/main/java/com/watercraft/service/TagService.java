package com.watercraft.service;

import java.util.List;

/** 博客标签（没有软删除，删除是真删）。 */
public interface TagService {

    /** 标签 + 引用文章数 */
    record TagVo(Long id, String name, String slug, Integer articleCount) {
    }

    record TagCommand(String name, String slug) {
    }

    List<TagVo> list();

    Long create(TagCommand command);

    void update(Long id, TagCommand command);

    void delete(Long id);
}
