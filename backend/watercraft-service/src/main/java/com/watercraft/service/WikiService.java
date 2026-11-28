package com.watercraft.service;

import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Wiki 词条服务。
 *
 * <p>和博客的区别：
 * <ul>
 *   <li>词条以 {@code keyword} 作为对外标识（不是 id），中文直接当路径</li>
 *   <li>词条分 {@code category}：{@code caritas} 与 {@code period}，两组结构一样、归类不同</li>
 *   <li>每次保存都会留一份历史快照（{@code wiki_entry_revision}），可回溯</li>
 *   <li>没有阅读量、没有标签、没有发布时间——词条是"长期维护的一页"，不是"一期内容"</li>
 * </ul>
 */
public interface WikiService {

    /** 词条分类，值是写进库里的字符串 */
    String CATEGORY_CARITAS = "caritas";
    String CATEGORY_PERIOD = "period";

    /** 列表项：不含正文，带一小段摘要 */
    record WikiSummary(
            Long id,
            String keyword,
            String category,
            String title,
            Integer status,
            Integer version,
            String excerpt,
            OffsetDateTime updatedAt
    ) {
    }

    /** 详情：含 Markdown 原文与渲染后的 HTML */
    record WikiDetail(
            Long id,
            String keyword,
            String category,
            String title,
            String contentMd,
            String contentHtml,
            Long authorId,
            Integer status,
            Integer version,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    /**
     * 新增 / 修改入参。更新时 version 必填。
     *
     * @param category 分类，空则默认 {@code caritas}
     * @param editorId 本次编辑者（由 Controller 从登录态取，Service 不认识 Web 层）
     * @param remark   提交说明，写进历史快照
     */
    record WikiCommand(
            String keyword,
            String category,
            String title,
            String contentMd,
            String remark,
            Integer status,
            Long editorId,
            Integer version
    ) {
    }

    /** 历史版本条目（不含正文） */
    record RevisionSummary(
            Long id,
            Long entryId,
            Integer version,
            String remark,
            Long editorId,
            OffsetDateTime createdAt
    ) {
    }

    /**
     * 分页 + 搜索（关键词 / 标题）。
     *
     * @param category      分类过滤，null 表示不过滤
     * @param onlyPublished true 时只返回已发布（访客视角）
     */
    PageResult<WikiSummary> page(PageQuery pageQuery, String query, String category, boolean onlyPublished);

    /** 按 keyword 取（大小写不敏感）；访客只能读已发布 */
    WikiDetail detailByKeyword(String keyword, boolean onlyPublished);

    WikiDetail detailById(Long id);

    Long create(WikiCommand command);

    void update(Long id, WikiCommand command);

    void delete(Long id);

    /** 某个词条的历史版本，按版本号倒序 */
    List<RevisionSummary> revisions(Long entryId);

    /** 某一版的内容 */
    WikiDetail revisionDetail(Long revisionId);
}
