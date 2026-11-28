package com.watercraft.service;

import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 生活记录服务。
 *
 * <p>一条记录 = 一段时间、一个地点、几张图加几句话。
 * 排序按「发生时间」，没有发生时间就退回创建时间 —— 这样补录的旧照片不会顶到最前面。
 */
public interface LifeService {

    /** 列表项：不含正文，图片只给第一张当封面用 */
    record MomentSummary(
            Long id,
            String title,
            String mood,
            String location,
            String coverUrl,
            int imageCount,
            OffsetDateTime takenAt,
            OffsetDateTime createdAt
    ) {
    }

    /** 详情：完整图片列表与正文 */
    record MomentDetail(
            Long id,
            String title,
            String contentMd,
            List<String> images,
            String mood,
            String location,
            OffsetDateTime takenAt,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    record MomentCommand(
            String title,
            String contentMd,
            List<String> images,
            String mood,
            String location,
            OffsetDateTime takenAt
    ) {
    }

    PageResult<MomentSummary> page(PageQuery pageQuery);

    MomentDetail detail(Long id);

    Long create(MomentCommand command);

    void update(Long id, MomentCommand command);

    void delete(Long id);
}
