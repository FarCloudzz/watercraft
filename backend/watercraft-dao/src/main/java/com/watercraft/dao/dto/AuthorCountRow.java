package com.watercraft.dao.dto;

/**
 * 按原作者聚合的篇数（目录页用）。
 *
 * @param author 原作者
 * @param cnt    篇数
 */
public record AuthorCountRow(String author, Long cnt) {
}
