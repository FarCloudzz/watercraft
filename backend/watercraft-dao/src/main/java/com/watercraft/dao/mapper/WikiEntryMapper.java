package com.watercraft.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.watercraft.dao.entity.WikiEntry;

/**
 * 词条 Mapper。
 *
 * <p>搜索用 {@code keyword} / {@code title} 上的 pg_trgm 索引，
 * 所以走 MyBatis-Plus 的 {@code like} 即可命中索引，不需要额外 SQL。
 */
public interface WikiEntryMapper extends BaseMapper<WikiEntry> {
}
