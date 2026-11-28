package com.watercraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.watercraft.common.exception.BizException;
import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.ErrorCode;
import com.watercraft.common.result.PageResult;
import com.watercraft.dao.dto.ArticleBriefRow;
import com.watercraft.dao.entity.BlogArticle;
import com.watercraft.dao.entity.BlogArticleRevision;
import com.watercraft.dao.mapper.BlogArticleMapper;
import com.watercraft.dao.mapper.BlogArticleRevisionMapper;
import com.watercraft.dao.mapper.BlogArticleTagMapper;
import com.watercraft.dao.mapper.BlogCategoryMapper;
import com.watercraft.dao.mapper.BlogTagMapper;
import com.watercraft.service.ArticleService;
import com.watercraft.service.markdown.HtmlSanitizer;
import com.watercraft.service.markdown.MarkdownRenderer;
import com.watercraft.service.support.HtmlTitleUtils;
import com.watercraft.service.support.SlugUtils;



import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class ArticleServiceImpl implements ArticleService {

    private static final int SLUG_MAX = 200;
    private static final int SUMMARY_MAX = 200;

    private static final int STATUS_DRAFT = 0;
    private static final int STATUS_PUBLISHED = 1;
    private static final int STATUS_ARCHIVED = 2;

    /** 摘要自动提取时的空白归一化 */
    private static final Pattern SPACES = Pattern.compile("\\s+");

    private final BlogArticleMapper articleMapper;
    private final BlogArticleTagMapper articleTagMapper;
    private final BlogCategoryMapper categoryMapper;
    private final BlogTagMapper tagMapper;
    private final BlogArticleRevisionMapper revisionMapper;
    private final MarkdownRenderer markdownRenderer;
    private final HtmlSanitizer htmlSanitizer;

    public ArticleServiceImpl(BlogArticleMapper articleMapper,
                              BlogArticleTagMapper articleTagMapper,
                              BlogCategoryMapper categoryMapper,
                              BlogTagMapper tagMapper,
                              BlogArticleRevisionMapper revisionMapper,
                              MarkdownRenderer markdownRenderer,
                              HtmlSanitizer htmlSanitizer) {
        this.articleMapper = articleMapper;
        this.articleTagMapper = articleTagMapper;
        this.categoryMapper = categoryMapper;
        this.tagMapper = tagMapper;
        this.revisionMapper = revisionMapper;
        this.markdownRenderer = markdownRenderer;
        this.htmlSanitizer = htmlSanitizer;
    }

    @Override
    public PageResult<ArticleSummary> page(PageQuery pageQuery, ArticleQuery query, boolean onlyPublished) {
        // 访客视角：无论前端传什么 status，都只返回已发布。
        // 注意别写成三元表达式 —— int 与可能为 null 的 Integer 混在一起会被拆箱成 int，
        // query.status() 为 null 时直接 NPE。
        Integer status;
        if (onlyPublished) {
            status = STATUS_PUBLISHED;
        } else {
            status = query == null ? null : query.status();
        }

        Page<BlogArticle> page = new Page<>(pageQuery.getPageNum(), pageQuery.getPageSize());
        IPage<BlogArticle> result = articleMapper.selectPageFiltered(
                page,
                status,
                query == null ? null : query.categoryId(),
                query == null ? null : query.tagId(),
                query == null ? null : trimToNull(query.keyword()),
                query == null ? null : trimToNull(query.author()),
                query == null ? null : query.original());

        List<ArticleSummary> list = new ArrayList<>(result.getRecords().size());
        for (BlogArticle article : result.getRecords()) {
            list.add(toSummary(article));
        }
        return PageResult.of(list, result.getTotal());
    }

    @Override
    public BlogStats stats() {
        List<AuthorCount> authors = articleMapper.selectAuthorCounts().stream()
                .map(row -> new AuthorCount(row.author(), row.cnt() == null ? 0 : row.cnt()))
                .toList();
        List<YearCount> years = articleMapper.selectYearCounts().stream()
                .map(row -> new YearCount(row.year() == null ? 0 : row.year(),
                        row.cnt() == null ? 0 : row.cnt()))
                .toList();

        long total = articleMapper.selectCount(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, STATUS_PUBLISHED));
        long dated = articleMapper.selectCount(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, STATUS_PUBLISHED)
                .isNotNull(BlogArticle::getPublishedAt));

        return new BlogStats(total, dated, authors, years);
    }

    @Override
    public String preview(String contentMd) {
        return markdownRenderer.render(contentMd == null ? "" : contentMd);
    }

    @Override
    public ArticleNeighbors neighborsBySlug(String slug) {
        BlogArticle article = articleMapper.selectOne(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getSlug, slug)
                .last("limit 1"));
        if (article == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "文章不存在：" + slug);
        }
        Long id = article.getId();
        return new ArticleNeighbors(
                toNeighbor(articleMapper.selectPrev(id)),
                toNeighbor(articleMapper.selectNext(id)),
                toNeighbor(articleMapper.selectRandom(id)));
    }

    private static ArticleNeighbor toNeighbor(ArticleBriefRow row) {
        return row == null ? null : new ArticleNeighbor(row.id(), row.title(), row.slug());
    }

    @Override
    public ArticleDetail detailById(Long id) {
        BlogArticle article = articleMapper.selectById(id);
        if (article == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "文章不存在");
        }
        return toDetail(article);
    }

    @Override
    @Transactional
    public ArticleDetail detailBySlug(String slug, boolean onlyPublished) {
        BlogArticle article = articleMapper.selectOne(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getSlug, slug)
                .last("limit 1"));
        if (article == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "文章不存在：" + slug);
        }
        // 访客不能通过 slug 看未发布内容，统一按 404 处理，不透露"存在但不可见"
        if (onlyPublished && (article.getStatus() == null || article.getStatus() != STATUS_PUBLISHED)) {
            throw BizException.of(ErrorCode.NOT_FOUND, "文章不存在：" + slug);
        }

        articleMapper.incrementViewCount(article.getId());
        article.setViewCount(article.getViewCount() == null ? 1L : article.getViewCount() + 1);

        return toDetail(article);
    }

    @Override
    @Transactional
    public Long create(ArticleCommand command) {
        BlogArticle entity = new BlogArticle();
        apply(entity, command, null);

        entity.setViewCount(0L);
        entity.setVersion(0);
        if (entity.getStatus() != null && entity.getStatus() == STATUS_PUBLISHED) {
            entity.setPublishedAt(OffsetDateTime.now());
        }

        try {
            articleMapper.insert(entity);
        } catch (DuplicateKeyException e) {
            throw BizException.of(ErrorCode.DUPLICATE_SLUG, "该 slug 已被占用：" + entity.getSlug());
        }

        replaceTags(entity.getId(), command.tagIds());
        saveRevision(entity, command, entity.getId(), 0);
        return entity.getId();
    }

    @Override
    @Transactional
    public void update(Long id, ArticleCommand command) {
        BlogArticle existing = articleMapper.selectById(id);
        if (existing == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "文章不存在");
        }
        if (command.version() == null) {
            throw new BizException(400, "更新文章必须带 version（乐观锁）");
        }

        BlogArticle patch = new BlogArticle();
        patch.setId(id);
        patch.setVersion(command.version());
        apply(patch, command, id);

        // 首次发布才写发布时间：必须是「非发布 → 发布」的状态跃迁。
        // 只判断 publishedAt 为空是不够的 —— 导入的历史内容本来就是「已发布但没有日期」，
        // 那样只要改个标题就会被打上今天的日期。
        if (patch.getStatus() != null && patch.getStatus() == STATUS_PUBLISHED
                && existing.getStatus() != null && existing.getStatus() != STATUS_PUBLISHED
                && existing.getPublishedAt() == null) {
            patch.setPublishedAt(OffsetDateTime.now());
        }

        int rows;
        try {
            rows = articleMapper.updateById(patch);
        } catch (DuplicateKeyException e) {
            throw BizException.of(ErrorCode.DUPLICATE_SLUG, "该 slug 已被占用：" + patch.getSlug());
        }

        if (rows == 0) {
            throw BizException.of(ErrorCode.CONFLICT, "内容已被其他人修改，请刷新后重试");
        }

        replaceTags(id, command.tagIds());

        // 标题 / 摘要 / 正文都没动（比如只改了标签或置顶）就不记版本，避免历史被无意义的保存刷满
        boolean contentChanged = !equalsSafe(patch.getTitle(), existing.getTitle())
                || !equalsSafe(patch.getSummary(), existing.getSummary())
                || !equalsSafe(patch.getContentMd(), existing.getContentMd());
        if (contentChanged) {
            // 落库后版本号已经是 command.version() + 1
            saveRevision(patch, command, id, command.version() + 1);
        }
    }

    @Override
    @Transactional
    public void publish(Long id) {
        BlogArticle existing = articleMapper.selectById(id);
        if (existing == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "文章不存在");
        }

        BlogArticle patch = new BlogArticle();
        patch.setId(id);
        patch.setStatus(STATUS_PUBLISHED);
        if (existing.getPublishedAt() == null) {
            patch.setPublishedAt(OffsetDateTime.now());
        }
        // 发布是独立动作，不带 version —— 乐观锁只管内容编辑
        articleMapper.updateById(patch);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (articleMapper.selectById(id) == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "文章不存在");
        }
        // 无物理外键：关联表要手动清
        articleTagMapper.deleteByArticleId(id);
        articleMapper.deleteById(id);
    }

    // ------------------------------------------------------------------ 内部

    private void apply(BlogArticle target, ArticleCommand command, Long selfId) {
        if (command == null || !StringUtils.hasText(command.title())) {
            throw new BizException(400, "文章标题不能为空");
        }
        String title = command.title().trim();

        String slug = StringUtils.hasText(command.slug())
                ? command.slug().trim().toLowerCase()
                : SlugUtils.fromTitle(title, SLUG_MAX);
        if (!StringUtils.hasText(slug)) {
            slug = SlugUtils.fallback();
        }
        ensureSlugUnique(slug, selfId);

        int status = command.status() == null ? STATUS_DRAFT : command.status();
        if (status != STATUS_DRAFT && status != STATUS_PUBLISHED && status != STATUS_ARCHIVED) {
            throw new BizException(400, "状态只能是 0 草稿 / 1 已发布 / 2 已归档");
        }

        if (command.categoryId() != null && categoryMapper.selectById(command.categoryId()) == null) {
            throw new BizException(400, "分类不存在：" + command.categoryId());
        }

        String contentMd = command.contentMd() == null ? "" : command.contentMd();
        // 关键一步：服务端渲染 + 消毒
        String contentHtml = HtmlTitleUtils.stripLeadingTitle(markdownRenderer.render(contentMd), title);

        String summary = StringUtils.hasText(command.summary())
                ? command.summary().trim()
                : summarize(contentHtml);

        target.setTitle(title);
        target.setSlug(slug);
        target.setSummary(summary);
        target.setCoverUrl(trimToNull(command.coverUrl()));
        target.setContentMd(contentMd);
        target.setContentHtml(contentHtml);
        target.setCategoryId(command.categoryId());
        target.setStatus(status);
        target.setIsTop(Boolean.TRUE.equals(command.isTop()));
        // 来源信息：只有导入的历史内容才有，手写文章传 null
        target.setSourceAuthor(trimToNull(command.sourceAuthor()));
        target.setSourceUrl(trimToNull(command.sourceUrl()));
    }

    private void ensureSlugUnique(String slug, Long selfId) {
        LambdaQueryWrapper<BlogArticle> wrapper = new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getSlug, slug);
        if (selfId != null) {
            wrapper.ne(BlogArticle::getId, selfId);
        }
        Long count = articleMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw BizException.of(ErrorCode.DUPLICATE_SLUG, "该 slug 已被占用：" + slug);
        }
    }

    /**
     * 存一份快照。
     *
     * <p>版本号由调用方显式给，**不能靠 {@code command.version() != null} 判断新建还是更新**：
     * 后台新建时前端也会带一个 0，那样会把首版算成 1，第二次保存就撞
     * {@code (article_id, version)} 唯一索引，连整次更新一起回滚。
     */
    private void saveRevision(BlogArticle source, ArticleCommand command, Long articleId, int version) {
        BlogArticleRevision revision = new BlogArticleRevision();
        revision.setArticleId(articleId);
        revision.setVersion(version);
        revision.setTitle(source.getTitle());
        revision.setSummary(source.getSummary());
        revision.setContentMd(nullToEmpty(source.getContentMd()));
        revision.setContentHtml(nullToEmpty(source.getContentHtml()));
        revision.setEditorId(command.editorId());
        revision.setRemark(command.remark());
        revisionMapper.insert(revision);
    }

    @Override
    public List<ArticleRevision> revisions(Long articleId) {
        List<BlogArticleRevision> rows = revisionMapper.selectList(new LambdaQueryWrapper<BlogArticleRevision>()
                .eq(BlogArticleRevision::getArticleId, articleId)
                .orderByDesc(BlogArticleRevision::getVersion)
                .orderByDesc(BlogArticleRevision::getId));
        List<ArticleRevision> list = new ArrayList<>(rows.size());
        for (BlogArticleRevision row : rows) {
            list.add(new ArticleRevision(row.getId(), row.getArticleId(), row.getVersion(),
                    row.getTitle(), row.getRemark(), row.getEditorId(), row.getCreatedAt()));
        }
        return list;
    }

    @Override
    public ArticleRevisionDetail revisionDetail(Long revisionId) {
        BlogArticleRevision row = revisionMapper.selectById(revisionId);
        if (row == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "历史版本不存在");
        }
        return new ArticleRevisionDetail(row.getArticleId(), row.getVersion(), row.getTitle(),
                row.getSummary(), row.getContentMd(), row.getContentHtml(), row.getCreatedAt());
    }

    private static boolean equalsSafe(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    /** 差量太重，这里直接「全删再插」—— 一篇文章的标签通常个位数 */
    private void replaceTags(Long articleId, List<Long> tagIds) {
        articleTagMapper.deleteByArticleId(articleId);
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }

        Set<Long> distinct = new LinkedHashSet<>(tagIds);
        for (Long tagId : distinct) {
            if (tagId == null) {
                continue;
            }
            if (tagMapper.selectById(tagId) == null) {
                throw new BizException(400, "标签不存在：" + tagId);
            }
            articleTagMapper.insertLink(articleId, tagId);
        }
    }

    /**
     * 去掉正文开头那个和标题重复的 {@code <h1>}。
     *
     * <p>写 Markdown 时习惯性会写 `# 标题`，但详情页的标题栏已经渲染过一遍，
     * 页面上就会出现两个一模一样的大标题。这里在渲染后兜底：首元素是 h1 且文字与标题一致就删掉。
     */


    /**
     * 从**已消毒的 HTML** 抽摘要。
     *
     * <p>为什么不是从 Markdown 原文抽：原文里可能带 {@code <script>}、表格竖线、列表符号，
     * 直接截断会把源码写进摘要字段（虽然只是纯文本不会执行，但很难看）。
     * 从消毒后的 HTML 取纯文本，顺带解决了 Markdown 语法残留。
     */
    private String summarize(String sanitizedHtml) {
        String text = htmlSanitizer.toSummaryText(sanitizedHtml);
        text = SPACES.matcher(text).replaceAll(" ").trim();

        if (text.isEmpty()) {
            return null;
        }
        // 截断时补省略号，否则列表里会看到半截话
        return text.length() <= SUMMARY_MAX ? text : text.substring(0, SUMMARY_MAX) + "…";
    }

    private ArticleSummary toSummary(BlogArticle article) {
        return new ArticleSummary(
                article.getId(),
                article.getTitle(),
                article.getSlug(),
                article.getSummary(),
                article.getCoverUrl(),
                article.getCategoryId(),
                article.getStatus(),
                article.getIsTop(),
                article.getViewCount(),
                article.getPublishedAt(),
                article.getCreatedAt(),
                article.getSourceAuthor()
        );
    }

    private ArticleDetail toDetail(BlogArticle article) {
        List<TagBrief> tags = articleMapper.selectTagBriefs(article.getId()).stream()
                .map(row -> new TagBrief(row.getId(), row.getName(), row.getSlug()))
                .toList();

        return new ArticleDetail(
                article.getId(),
                article.getTitle(),
                article.getSlug(),
                article.getSummary(),
                article.getCoverUrl(),
                article.getContentMd(),
                article.getContentHtml(),
                article.getCategoryId(),
                article.getStatus(),
                article.getIsTop(),
                article.getViewCount(),
                article.getPublishedAt(),
                article.getCreatedAt(),
                article.getUpdatedAt(),
                article.getVersion(),
                tags,
                article.getSourceAuthor(),
                article.getSourceUrl()
        );
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
