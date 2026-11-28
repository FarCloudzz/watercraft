package com.watercraft.dao.dto;

/**
 * 文章简要信息（上一篇 / 下一篇 / 随机一篇用）。
 *
 * @param id    文章 id
 * @param title 标题
 * @param slug  访问路径
 */
public record ArticleBriefRow(Long id, String title, String slug) {
}
