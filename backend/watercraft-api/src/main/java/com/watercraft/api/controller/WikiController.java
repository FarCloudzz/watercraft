package com.watercraft.api.controller;

import com.watercraft.api.security.CurrentUserHolder;
import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;
import com.watercraft.common.result.Result;
import com.watercraft.service.WikiService;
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
 * Wiki 词条接口。
 *
 * <p>访客可读的是 {@code GET /wiki/entries} 与 {@code GET /wiki/entries/{keyword}}，
 * 且只会拿到已发布词条（Controller 按登录态强制 onlyPublished）。
 * 写接口需要 {@code content:wiki:*} 权限；历史版本也要求登录——它是编辑侧的产物。
 */
@RestController
@RequestMapping("/wiki")
public class WikiController {

    private final WikiService wikiService;

    public WikiController(WikiService wikiService) {
        this.wikiService = wikiService;
    }

    /** 分页 + 搜索：query 同时匹配 keyword 与 title；category 过滤分类（caritas / period） */
    @GetMapping("/entries")
    public Result<PageResult<WikiService.WikiSummary>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String category) {
        boolean anonymous = CurrentUserHolder.nullable() == null;
        return Result.ok(wikiService.page(pageQuery, query, category, anonymous));
    }

    /** 后台编辑：按 id 取，含 contentMd 与 version */
    @GetMapping("/entries/id/{id}")
    public Result<WikiService.WikiDetail> detailById(@PathVariable Long id) {
        return Result.ok(wikiService.detailById(id));
    }

    /** 前台阅读：按 keyword 取（大小写不敏感），访客只能读已发布 */
    @GetMapping("/entries/{keyword}")
    public Result<WikiService.WikiDetail> detailByKeyword(@PathVariable String keyword) {
        boolean anonymous = CurrentUserHolder.nullable() == null;
        return Result.ok(wikiService.detailByKeyword(keyword, anonymous));
    }

    @PostMapping("/entries")
    @PreAuthorize("hasAuthority('content:wiki:create')")
    public Result<Long> create(@RequestBody WikiService.WikiCommand command) {
        return Result.ok(wikiService.create(withEditor(command)));
    }

    @PutMapping("/entries/{id}")
    @PreAuthorize("hasAuthority('content:wiki:update')")
    public Result<Void> update(@PathVariable Long id, @RequestBody WikiService.WikiCommand command) {
        wikiService.update(id, withEditor(command));
        return Result.ok();
    }

    @DeleteMapping("/entries/{id}")
    @PreAuthorize("hasAuthority('content:wiki:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        wikiService.delete(id);
        return Result.ok();
    }

    /** 历史版本列表（不含正文） */
    @GetMapping("/entries/{id}/revisions")
    @PreAuthorize("hasAuthority('content:wiki:list')")
    public Result<List<WikiService.RevisionSummary>> revisions(@PathVariable Long id) {
        return Result.ok(wikiService.revisions(id));
    }

    /** 某一版的内容 */
    @GetMapping("/revisions/{id}")
    @PreAuthorize("hasAuthority('content:wiki:list')")
    public Result<WikiService.WikiDetail> revisionDetail(@PathVariable Long id) {
        return Result.ok(wikiService.revisionDetail(id));
    }

    /** 编辑者由登录态决定，前端不用传（也传不了） */
    private WikiService.WikiCommand withEditor(WikiService.WikiCommand command) {
        Long editorId = CurrentUserHolder.require().userId();
        return new WikiService.WikiCommand(
                command.keyword(),
                command.category(),
                command.title(),
                command.contentMd(),
                command.remark(),
                command.status(),
                editorId,
                command.version());
    }
}
