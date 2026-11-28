package com.watercraft.api.controller;

import com.watercraft.api.security.CurrentUserHolder;
import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;
import com.watercraft.common.result.Result;
import com.watercraft.service.ArticleService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 博客文章。
 *
 * <p>M2a 阶段所有接口都要求登录（后台视角）；面向访客的公开读接口留到 M3/M4，
 * 届时只需要在 SecurityConfig 里放开对应 GET。
 */
@RestController
@RequestMapping("/blog/articles")
public class BlogArticleController {

    private final ArticleService articleService;

    public BlogArticleController(ArticleService articleService) {
        this.articleService = articleService;
    }

    /** 分页 + 筛选：categoryId / tagId / keyword / author / original / status（status 仅登录后有效） */
    @GetMapping
    public Result<PageResult<ArticleService.ArticleSummary>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long tagId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) Boolean original,
            @RequestParam(required = false) Integer status) {
        boolean anonymous = CurrentUserHolder.nullable() == null;
        return Result.ok(articleService.page(pageQuery,
                new ArticleService.ArticleQuery(categoryId, tagId, keyword, status, author, original), anonymous));
    }

    /** 目录页统计：总数、作者分布、年份分布（只统计已发布） */
    @GetMapping("/stats")
    public Result<ArticleService.BlogStats> stats() {
        return Result.ok(articleService.stats());
    }

    /** 后台编辑：按 id 取，含 contentMd 与 version（必须登录） */
    @GetMapping("/id/{id}")
    public Result<ArticleService.ArticleDetail> detailById(@PathVariable Long id) {
        return Result.ok(articleService.detailById(id));
    }

    /** 前台阅读：按 slug 取，顺带 +1 阅读量；访客只能读到已发布 */
    @GetMapping("/slug/{slug}")
    public Result<ArticleService.ArticleDetail> detailBySlug(@PathVariable String slug) {
        boolean anonymous = CurrentUserHolder.nullable() == null;
        return Result.ok(articleService.detailBySlug(slug, anonymous));
    }

    /** 历史版本列表（不含正文） */
    @GetMapping("/{id}/revisions")
    @PreAuthorize("hasAuthority('content:article:list')")
    public Result<List<ArticleService.ArticleRevision>> revisions(@PathVariable Long id) {
        return Result.ok(articleService.revisions(id));
    }

    /** 某一版的内容 */
    @GetMapping("/revisions/{id}")
    @PreAuthorize("hasAuthority('content:article:list')")
    public Result<ArticleService.ArticleRevisionDetail> revisionDetail(@PathVariable Long id) {
        return Result.ok(articleService.revisionDetail(id));
    }

    /** 编辑者由登录态决定，不信任请求体里的值 */
    private ArticleService.ArticleCommand withEditor(ArticleService.ArticleCommand command) {
        return new ArticleService.ArticleCommand(
                command.title(),
                command.slug(),
                command.summary(),
                command.coverUrl(),
                command.contentMd(),
                command.categoryId(),
                command.status(),
                command.isTop(),
                command.tagIds(),
                command.version(),
                command.sourceAuthor(),
                command.sourceUrl(),
                command.remark(),
                CurrentUserHolder.require().userId());
    }

    /** 阅读页底部：上一篇 / 下一篇 / 随机一篇（匿名可读，只返回已发布） */
    @GetMapping("/slug/{slug}/neighbors")
    public Result<ArticleService.ArticleNeighbors> neighbors(@PathVariable String slug) {
        return Result.ok(articleService.neighborsBySlug(slug));
    }

    /** 编辑器实时预览：只渲染 + 消毒，不落库（需登录，不在公开路径里） */
    @PostMapping("/preview")
    public Result<String> preview(@RequestBody PreviewCommand command) {
        return Result.ok(articleService.preview(command.contentMd()));
    }

    record PreviewCommand(String contentMd) {
    }

    @PostMapping
    @PreAuthorize("hasAuthority('content:article:create')")
    public Result<Long> create(@RequestBody ArticleService.ArticleCommand command) {
        return Result.ok(articleService.create(withEditor(command)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('content:article:update')")
    public Result<Void> update(@PathVariable Long id,
                               @RequestBody ArticleService.ArticleCommand command) {
        articleService.update(id, withEditor(command));
        return Result.ok();
    }

    @PutMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('content:article:publish')")
    public Result<Void> publish(@PathVariable Long id) {
        articleService.publish(id);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('content:article:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        articleService.delete(id);
        return Result.ok();
    }
}
