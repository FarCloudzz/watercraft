package com.watercraft.dao.dto;

/**
 * 按发布年份聚合的篇数（目录页用）。
 *
 * @param year 年份
 * @param cnt  篇数
 */
public record YearCountRow(Integer year, Long cnt) {
}
