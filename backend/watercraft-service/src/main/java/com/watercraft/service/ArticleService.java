package com.watercraft.service;

import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;

import java.time.OffsetDateTime;
import java.util.List;

/** 博客文章。 */
public interface ArticleService {

    /** 列表项（不含正文，省带宽） */
    record ArticleSummary(
            Long id,
            String title,
            String slug,
            String summary,
            String coverUrl,
            Long categoryId,
            Integer status,
            Boolean isTop,
            Long viewCount,
            OffsetDateTime publishedAt,
            OffsetDateTime createdAt,
            /** 原作者（导入内容才有），列表卡片用来做署名 */
            String sourceAuthor
    ) {
    }

    /** 详情（后台编辑拿 contentMd，前台阅读拿 contentHtml） */
    record ArticleDetail(
            Long id,
            String title,
            String slug,
            String summary,
            String coverUrl,
            String contentMd,
            String contentHtml,
            Long categoryId,
            Integer status,
            Boolean isTop,
            Long viewCount,
            OffsetDateTime publishedAt,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt,
            Integer version,
            List<TagBrief> tags,
            /** 原作者（导入内容才有，前台展示用） */
            String sourceAuthor,
            /** 原文链接（导入内容才有，前台展示用） */
            String sourceUrl
    ) {
    }

    /** 阅读页底部导航用的一篇文章 */
    record ArticleNeighbor(Long id, String title, String slug) {
    }

    /** 上一篇 / 下一篇 / 随机一篇（没有则为 null） */
    record ArticleNeighbors(ArticleNeighbor prev, ArticleNeighbor next, ArticleNeighbor random) {
    }

    record TagBrief(Long id, String name, String slug) {
    }

    /** 历史版本条目（不含正文） */
    record ArticleRevision(
            Long id,
            Long articleId,
            Integer version,
            String title,
            String remark,
            Long editorId,
            OffsetDateTime createdAt
    ) {
    }

    /** 某一版的内容 */
    record ArticleRevisionDetail(
            Long articleId,
            Integer version,
            String title,
            String summary,
            String contentMd,
            String contentHtml,
            OffsetDateTime createdAt
    ) {
    }

    /** 新增 / 修改入参；更新时 version 必填 */
    record ArticleCommand(
            String title,
            String slug,
            String summary,
            String coverUrl,
            String contentMd,
            Long categoryId,
            Integer status,
            Boolean isTop,
            List<Long> tagIds,
            Integer version,
            /** 原作者，仅导入内容使用 */
            String sourceAuthor,
            /** 原文链接，仅导入内容使用 */
            String sourceUrl,
            /** 提交说明，写进历史版本 */
            String remark,
            /** 本次编辑者，由 Controller 从登录态填，写进历史版本 */
            Long editorId
    ) {
        /** 不带来源信息的常规创建/更新（后台手写文章走这个） */
        public ArticleCommand(String title, String slug, String summary, String coverUrl,
                              String contentMd, Long categoryId, Integer status, Boolean isTop,
                              List<Long> tagIds, Integer version) {
            this(title, slug, summary, coverUrl, contentMd, categoryId, status, isTop,
                    tagIds, version, null, null, null, null);
        }
    }

    /** 列表筛选条件 */
    record ArticleQuery(Long categoryId, Long tagId, String keyword, Integer status,
                        /** 按原作者筛选（导入的历史内容才有） */
                        String author,
                        /** 只看原创（source_author 为空，即本站自己写的） */
                        Boolean original) {
        /** 不带作者筛选的常用组合 */
        public ArticleQuery(Long categoryId, Long tagId, String keyword, Integer status) {
            this(categoryId, tagId, keyword, status, null, null);
        }

        /** 带作者、不带原创筛选 */
        public ArticleQuery(Long categoryId, Long tagId, String keyword, Integer status, String author) {
            this(categoryId, tagId, keyword, status, author, null);
        }
    }

    /** 目录页用的作者聚合 */
    record AuthorCount(String name, long count) {
    }

    /** 目录页用的年份聚合 */
    record YearCount(int year, long count) {
    }

    /**
     * 目录页统计。
     *
     * @param total      已发布总数
     * @param datedCount 有发布日期的篇数（历史导入内容没有日期）
     */
    record BlogStats(long total, long datedCount, List<AuthorCount> authors, List<YearCount> years) {
    }

    BlogStats stats();

    /**
     * 编辑器实时预览：把 Markdown 渲染 + 消毒成 HTML，**不落库**。
     *
     * <p>放在服务端而不是前端做：渲染规则（commonmark 配置 + jsoup 白名单）只有一份，
     * 前端预览和最终发布的内容才会完全一致。
     */
    String preview(String contentMd);

    /**
     * 分页查询。
     *
     * @param onlyPublished true 时强制只返回已发布（访客视角），忽略 query 里的 status
     */
    PageResult<ArticleSummary> page(PageQuery pageQuery, ArticleQuery query, boolean onlyPublished);

    ArticleDetail detailById(Long id);

    /** 某篇文章的历史版本，按版本号倒序 */
    List<ArticleRevision> revisions(Long articleId);

    /** 某一版的内容 */
    ArticleRevisionDetail revisionDetail(Long revisionId);

    /** 上一篇 / 下一篇 / 随机一篇，只统计已发布 */
    ArticleNeighbors neighborsBySlug(String slug);

    /**
     * 按 slug 取，顺带 +1 阅读量。
     *
     * @param onlyPublished true 时草稿/归档一律当 404（防止访客猜到 slug 偷看未发布内容）
     */
    ArticleDetail detailBySlug(String slug, boolean onlyPublished);

    Long create(ArticleCommand command);

    /** @throws com.watercraft.common.exception.BizException 409 当 version 落后 */
    void update(Long id, ArticleCommand command);

    void publish(Long id);

    void delete(Long id);
}
