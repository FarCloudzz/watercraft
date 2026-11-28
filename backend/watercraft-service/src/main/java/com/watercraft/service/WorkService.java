package com.watercraft.service;

import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 作品服务。
 *
 * <p>作品和文章的区别：它是"简历上的东西"，有技术栈、仓库地址、演示地址、手动排序，
 * 但不需要标签、分类和阅读量。正文只在详情页渲染，列表页只用简介。
 */
public interface WorkService {

    int STATUS_HIDDEN = 0;
    int STATUS_SHOWN = 1;

    record WorkSummary(
            Long id,
            String title,
            String summary,
            String coverUrl,
            List<String> tech,
            String repoUrl,
            String demoUrl,
            Integer sort,
            Integer status,
            OffsetDateTime updatedAt
    ) {
    }

    record WorkDetail(
            Long id,
            String title,
            String summary,
            String coverUrl,
            String contentMd,
            /** 服务端把 contentMd 渲染并消毒后的 HTML */
            String contentHtml,
            List<String> tech,
            String repoUrl,
            String demoUrl,
            Integer sort,
            Integer status,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    record WorkCommand(
            String title,
            String summary,
            String coverUrl,
            String contentMd,
            List<String> tech,
            String repoUrl,
            String demoUrl,
            Integer sort,
            Integer status
    ) {
    }

    PageResult<WorkSummary> page(PageQuery pageQuery, boolean onlyShown);

    WorkDetail detail(Long id, boolean onlyShown);

    Long create(WorkCommand command);

    void update(Long id, WorkCommand command);

    void delete(Long id);
}
