package com.watercraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.watercraft.common.exception.BizException;
import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.ErrorCode;
import com.watercraft.common.result.PageResult;
import com.watercraft.dao.entity.WikiEntry;
import com.watercraft.dao.entity.WikiEntryRevision;
import com.watercraft.dao.mapper.WikiEntryMapper;
import com.watercraft.dao.mapper.WikiEntryRevisionMapper;
import com.watercraft.service.WikiService;
import com.watercraft.service.markdown.HtmlSanitizer;
import com.watercraft.service.markdown.MarkdownRenderer;
import com.watercraft.service.support.HtmlTitleUtils;
import com.watercraft.service.support.SlugUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class WikiServiceImpl implements WikiService {

    private static final int STATUS_DRAFT = 0;
    private static final int STATUS_PUBLISHED = 1;
    private static final int KEYWORD_MAX = 100;
    private static final int CATEGORY_MAX = 20;
    private static final int EXCERPT_MAX = 80;

    private final WikiEntryMapper entryMapper;
    private final WikiEntryRevisionMapper revisionMapper;
    private final MarkdownRenderer markdownRenderer;
    private final HtmlSanitizer htmlSanitizer;

    public WikiServiceImpl(WikiEntryMapper entryMapper,
                           WikiEntryRevisionMapper revisionMapper,
                           MarkdownRenderer markdownRenderer,
                           HtmlSanitizer htmlSanitizer) {
        this.entryMapper = entryMapper;
        this.revisionMapper = revisionMapper;
        this.markdownRenderer = markdownRenderer;
        this.htmlSanitizer = htmlSanitizer;
    }

    @Override
    public PageResult<WikiSummary> page(PageQuery pageQuery, String query, String category, boolean onlyPublished) {
        LambdaQueryWrapper<WikiEntry> wrapper = new LambdaQueryWrapper<>();
        if (onlyPublished) {
            wrapper.eq(WikiEntry::getStatus, STATUS_PUBLISHED);
        }
        if (StringUtils.hasText(category)) {
            wrapper.eq(WikiEntry::getCategory, category.trim().toLowerCase(Locale.ROOT));
        }
        String keyword = StringUtils.hasText(query) ? query.trim() : null;
        if (keyword != null) {
            // 走 keyword / title 上的 pg_trgm 索引
            wrapper.and(w -> w.like(WikiEntry::getKeyword, keyword)
                    .or()
                    .like(WikiEntry::getTitle, keyword));
        }
        wrapper.orderByDesc(WikiEntry::getUpdatedAt).orderByDesc(WikiEntry::getId);

        Page<WikiEntry> page = new Page<>(pageQuery.getPageNum(), pageQuery.getPageSize());
        IPage<WikiEntry> result = entryMapper.selectPage(page, wrapper);

        List<WikiSummary> list = new ArrayList<>(result.getRecords().size());
        for (WikiEntry entry : result.getRecords()) {
            list.add(toSummary(entry));
        }
        return PageResult.of(list, result.getTotal());
    }

    @Override
    public WikiDetail detailByKeyword(String keyword, boolean onlyPublished) {
        if (!StringUtils.hasText(keyword)) {
            throw new BizException(400, "关键词不能为空");
        }
        // 唯一索引建在 lower(keyword) 上，这里用同样的大小写不敏感匹配
        WikiEntry entry = entryMapper.selectOne(new LambdaQueryWrapper<WikiEntry>()
                .apply("lower(keyword) = {0}", keyword.trim().toLowerCase(Locale.ROOT))
                .last("limit 1"));
        if (entry == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "词条不存在：" + keyword);
        }
        if (onlyPublished && !Integer.valueOf(STATUS_PUBLISHED).equals(entry.getStatus())) {
            throw BizException.of(ErrorCode.NOT_FOUND, "词条不存在：" + keyword);
        }
        return toDetail(entry);
    }

    @Override
    public WikiDetail detailById(Long id) {
        return toDetail(requireEntry(id));
    }

    @Override
    @Transactional
    public Long create(WikiCommand command) {
        String title = requireTitle(command);
        String keyword = resolveKeyword(command.keyword(), title);

        WikiEntry entry = new WikiEntry();
        entry.setKeyword(keyword);
        entry.setCategory(resolveCategory(command.category()));
        entry.setTitle(title);
        entry.setContentMd(nullToEmpty(command.contentMd()));
        entry.setContentHtml(HtmlTitleUtils.stripLeadingTitle(
                markdownRenderer.render(entry.getContentMd()), title));
        entry.setStatus(normalizeStatus(command.status()));
        entry.setAuthorId(command.editorId());

        try {
            entryMapper.insert(entry);
        } catch (DuplicateKeyException e) {
            throw BizException.of(ErrorCode.DUPLICATE_KEYWORD, "词条已存在：" + keyword);
        }

        saveRevision(entry.getId(), entry.getVersion() == null ? 0 : entry.getVersion(),
                entry.getContentMd(), entry.getContentHtml(), command);
        return entry.getId();
    }

    @Override
    @Transactional
    public void update(Long id, WikiCommand command) {
        WikiEntry existing = requireEntry(id);
        if (command.version() == null) {
            throw new BizException(400, "更新词条必须带 version（乐观锁）");
        }
        // 先用请求里带的版本和库里比一次：@Version 的 WHERE 条件要用**请求的版本**，
        // 如果用 existing.getVersion()，并发提交永远命中，冲突就拦不住了。
        if (!command.version().equals(existing.getVersion())) {
            throw BizException.of(ErrorCode.CONFLICT, "词条已被其他人修改，请刷新后重试");
        }

        String title = requireTitle(command);
        String keyword = resolveKeyword(command.keyword(), title);
        String contentMd = nullToEmpty(command.contentMd());
        String contentHtml = HtmlTitleUtils.stripLeadingTitle(markdownRenderer.render(contentMd), title);

        WikiEntry patch = new WikiEntry();
        patch.setId(id);
        patch.setKeyword(keyword);
        patch.setCategory(resolveCategory(
                StringUtils.hasText(command.category()) ? command.category() : existing.getCategory()));
        patch.setTitle(title);
        patch.setContentMd(contentMd);
        patch.setContentHtml(contentHtml);
        patch.setStatus(normalizeStatus(command.status()));
        patch.setAuthorId(command.editorId());
        patch.setVersion(command.version());

        int rows;
        try {
            rows = entryMapper.updateById(patch);
        } catch (DuplicateKeyException e) {
            throw BizException.of(ErrorCode.DUPLICATE_KEYWORD, "词条已存在：" + keyword);
        }
        if (rows == 0) {
            // @Version 没命中：别人先改了
            throw BizException.of(ErrorCode.CONFLICT, "词条已被其他人修改，请刷新后重试");
        }

        // 正文没变就不记版本，避免自动保存把历史刷屏
        if (!contentMd.equals(nullToEmpty(existing.getContentMd()))) {
            int nextVersion = (existing.getVersion() == null ? 0 : existing.getVersion()) + 1;
            saveRevision(id, nextVersion, contentMd, contentHtml, command);
        }
    }

    @Override
    @Transactional
    public void delete(Long id) {
        requireEntry(id);
        entryMapper.update(null, new LambdaUpdateWrapper<WikiEntry>()
                .eq(WikiEntry::getId, id)
                .set(WikiEntry::getIsDeleted, 1));
    }

    @Override
    public List<RevisionSummary> revisions(Long entryId) {
        List<WikiEntryRevision> rows = revisionMapper.selectList(new LambdaQueryWrapper<WikiEntryRevision>()
                .eq(WikiEntryRevision::getEntryId, entryId)
                .orderByDesc(WikiEntryRevision::getVersion)
                .orderByDesc(WikiEntryRevision::getId));
        List<RevisionSummary> list = new ArrayList<>(rows.size());
        for (WikiEntryRevision row : rows) {
            list.add(new RevisionSummary(row.getId(), row.getEntryId(), row.getVersion(),
                    row.getRemark(), row.getEditorId(), row.getCreatedAt()));
        }
        return list;
    }

    @Override
    public WikiDetail revisionDetail(Long revisionId) {
        WikiEntryRevision row = revisionMapper.selectById(revisionId);
        if (row == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "历史版本不存在");
        }
        WikiEntry entry = entryMapper.selectById(row.getEntryId());
        return new WikiDetail(
                row.getEntryId(),
                entry == null ? null : entry.getKeyword(),
                entry == null ? null : entry.getCategory(),
                entry == null ? null : entry.getTitle(),
                row.getContentMd(),
                row.getContentHtml(),
                row.getEditorId(),
                entry == null ? null : entry.getStatus(),
                row.getVersion(),
                row.getCreatedAt(),
                row.getCreatedAt()
        );
    }

    // ---------------------------------------------------------------- 内部

    private WikiEntry requireEntry(Long id) {
        WikiEntry entry = entryMapper.selectById(id);
        if (entry == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "词条不存在");
        }
        return entry;
    }

    private String requireTitle(WikiCommand command) {
        if (!StringUtils.hasText(command.title())) {
            throw new BizException(400, "标题不能为空");
        }
        return command.title().trim();
    }

    private String resolveKeyword(String raw, String title) {
        String keyword = StringUtils.hasText(raw) ? raw.trim() : SlugUtils.fromTitle(title, KEYWORD_MAX);
        if (!StringUtils.hasText(keyword)) {
            throw new BizException(400, "关键词不能为空（也无法从标题生成）");
        }
        if (keyword.length() > KEYWORD_MAX) {
            keyword = keyword.substring(0, KEYWORD_MAX);
        }
        return keyword;
    }

    /** 分类为空默认 caritas；统一小写、限长 */
    private String resolveCategory(String raw) {
        String category = StringUtils.hasText(raw) ? raw.trim().toLowerCase(Locale.ROOT) : CATEGORY_CARITAS;
        if (category.length() > CATEGORY_MAX) {
            throw new BizException(400, "分类名过长（最多 " + CATEGORY_MAX + " 个字符）");
        }
        return category;
    }

    private int normalizeStatus(Integer status) {
        if (status == null) {
            return STATUS_PUBLISHED;
        }
        if (status != STATUS_DRAFT && status != STATUS_PUBLISHED) {
            throw new BizException(400, "状态只能是 0 草稿 / 1 已发布");
        }
        return status;
    }

    private void saveRevision(Long entryId, int version, String contentMd, String contentHtml, WikiCommand command) {
        WikiEntryRevision revision = new WikiEntryRevision();
        revision.setEntryId(entryId);
        revision.setVersion(version);
        revision.setContentMd(contentMd);
        revision.setContentHtml(contentHtml);
        revision.setEditorId(command.editorId());
        revision.setRemark(StringUtils.hasText(command.remark()) ? command.remark().trim() : null);
        revisionMapper.insert(revision);
    }

    private WikiSummary toSummary(WikiEntry entry) {
        return new WikiSummary(
                entry.getId(),
                entry.getKeyword(),
                entry.getCategory(),
                entry.getTitle(),
                entry.getStatus(),
                entry.getVersion(),
                excerptOf(entry.getContentHtml()),
                entry.getUpdatedAt()
        );
    }

    private WikiDetail toDetail(WikiEntry entry) {
        return new WikiDetail(
                entry.getId(),
                entry.getKeyword(),
                entry.getCategory(),
                entry.getTitle(),
                entry.getContentMd(),
                entry.getContentHtml(),
                entry.getAuthorId(),
                entry.getStatus(),
                entry.getVersion(),
                entry.getCreatedAt(),
                entry.getUpdatedAt()
        );
    }

    private String excerptOf(String html) {
        // 去掉标题与代码块：摘要里重复一遍标题没意义
        String text = htmlSanitizer.toSummaryText(html);
        if (text.length() <= EXCERPT_MAX) {
            return text;
        }
        return text.substring(0, EXCERPT_MAX) + "…";
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
