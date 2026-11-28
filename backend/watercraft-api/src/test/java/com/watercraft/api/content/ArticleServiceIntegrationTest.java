package com.watercraft.api.content;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.watercraft.common.exception.BizException;
import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;
import com.watercraft.dao.entity.BlogCategory;
import com.watercraft.dao.mapper.BlogArticleTagMapper;
import com.watercraft.dao.mapper.BlogCategoryMapper;
import com.watercraft.service.ArticleService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 文章域业务规则测试。
 *
 * <p>重点覆盖：Markdown 落库 + 消毒、乐观锁 409、slug 冲突、标签差量、筛选与搜索、阅读量自增。
 */
@SpringBootTest
@ActiveProfiles({"local", "test"})
@Transactional
class ArticleServiceIntegrationTest {

    private static final String MD = """
            # 标题

            正文段落，包含 **粗体** 与 `行内代码`。

            ```java
            int a = 1;
            ```

            <script>alert('xss')</script>
            """;

    @Autowired
    private ArticleService articleService;

    @Autowired
    private BlogCategoryMapper categoryMapper;

    @Autowired
    private BlogArticleTagMapper articleTagMapper;

    private Long techCategoryId() {
        BlogCategory tech = categoryMapper.selectOne(
                new LambdaQueryWrapper<BlogCategory>().eq(BlogCategory::getSlug, "tech"));
        assertThat(tech).isNotNull();
        return tech.getId();
    }

    private Long createDraft(String title) {
        return articleService.create(new ArticleService.ArticleCommand(
                title, null, null, null, MD, techCategoryId(), 0, false, List.of(), null));
    }

    @Test
    @DisplayName("新建草稿：渲染 HTML 落库、script 被剥、版本与阅读量归零")
    void createRendersAndSanitizes() {
        Long id = createDraft("Watercraft 入门");

        ArticleService.ArticleDetail detail = articleService.detailById(id);

        assertThat(detail.status()).isZero();
        assertThat(detail.version()).isZero();
        assertThat(detail.viewCount()).isZero();
        assertThat(detail.slug()).isEqualTo("watercraft-入门");
        assertThat(detail.contentHtml())
                .contains("<h1>标题</h1>")
                .contains("<strong>粗体</strong>")
                .contains("language-java")
                .doesNotContain("<script")
                .doesNotContain("alert(");
    }

    @Test
    @DisplayName("摘要留空时自动从消毒后的 HTML 提取，不含 Markdown 符号与脚本源码")
    void extractsSummaryWhenBlank() {
        Long id = createDraft("摘要测试");

        String summary = articleService.detailById(id).summary();

        assertThat(summary).isNotBlank();
        assertThat(summary).contains("正文段落");
        assertThat(summary)
                .doesNotContain("#")
                .doesNotContain("```")
                .doesNotContain("<script")
                .doesNotContain("alert(")
                .doesNotContain("|");
    }

    @Test
    @DisplayName("标签关联：新建时写入，详情能读出来")
    void linksTags() {
        // 种子里 1 = Spring Boot, 2 = Vue, 3 = PostgreSQL
        Long id = articleService.create(new ArticleService.ArticleCommand(
                "标签测试", null, null, null, "# 正文", techCategoryId(), 0, false, List.of(2L, 3L), null));

        assertThat(articleService.detailById(id).tags())
                .extracting(ArticleService.TagBrief::id)
                .containsExactly(2L, 3L);
    }

    @Test
    @DisplayName("引用不存在的标签返回 400")
    void rejectsUnknownTag() {
        assertThatThrownBy(() -> articleService.create(new ArticleService.ArticleCommand(
                "坏标签", null, null, null, "x", null, 0, false, List.of(99999L), null)))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("标签不存在");
    }

    @Test
    @DisplayName("slug 重复返回 1004")
    void rejectsDuplicateSlug() {
        // 种子里已有 hello-watercraft
        assertThatThrownBy(() -> articleService.create(new ArticleService.ArticleCommand(
                "重复", "hello-watercraft", null, null, "x", null, 0, false, List.of(), null)))
                .isInstanceOfSatisfying(BizException.class,
                        e -> assertThat(e.getCode()).isEqualTo(1004));
    }

    @Test
    @DisplayName("乐观锁：version 正确则更新成功并自增；过期的 version 返回 409")
    void optimisticLock() {
        Long id = createDraft("乐观锁测试");

        articleService.update(id, new ArticleService.ArticleCommand(
                "乐观锁测试（改）", null, null, null, "# 新内容", techCategoryId(), 0, false, List.of(), 0));
        assertThat(articleService.detailById(id).version()).isEqualTo(1);

        // 再用旧的 version 0 更新 → 冲突
        assertThatThrownBy(() -> articleService.update(id, new ArticleService.ArticleCommand(
                "再次修改", null, null, null, "# 更内容", techCategoryId(), 0, false, List.of(), 0)))
                .isInstanceOfSatisfying(BizException.class,
                        e -> assertThat(e.getCode()).isEqualTo(409));
    }

    @Test
    @DisplayName("更新时不带 version 返回 400")
    void requiresVersionOnUpdate() {
        Long id = createDraft("缺 version");

        assertThatThrownBy(() -> articleService.update(id, new ArticleService.ArticleCommand(
                "缺 version", null, null, null, "x", null, 0, false, List.of(), null)))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("version");
    }

    @Test
    @DisplayName("发布：状态变 1 且写入 published_at")
    void publishSetsTimestamp() {
        Long id = createDraft("发布测试");
        assertThat(articleService.detailById(id).publishedAt()).isNull();

        articleService.publish(id);

        ArticleService.ArticleDetail detail = articleService.detailById(id);
        assertThat(detail.status()).isEqualTo(1);
        assertThat(detail.publishedAt()).isNotNull();
    }

    @Test
    @DisplayName("按 slug 读取时阅读量 +1")
    void incrementsViewCount() {
        Long id = createDraft("阅读量测试");
        String slug = articleService.detailById(id).slug();

        articleService.detailBySlug(slug, false);
        ArticleService.ArticleDetail second = articleService.detailBySlug(slug, false);

        assertThat(second.viewCount()).isEqualTo(2L);
    }

    @Test
    @DisplayName("分页筛选：按状态、分类、关键词都能命中自己")
    void filtersByStatusCategoryAndKeyword() {
        Long id = createDraft("独一无二的关键词XYZ");

        ArticleService.ArticleQuery query = new ArticleService.ArticleQuery(
                techCategoryId(), null, "XYZ", 0);
        PageResult<ArticleService.ArticleSummary> result = articleService.page(new PageQuery(), query, false);

        assertThat(result.list()).extracting(ArticleService.ArticleSummary::id).contains(id);
        assertThat(result.list()).allMatch(item -> item.status() == 0);
        assertThat(result.list()).allMatch(item -> item.categoryId().equals(techCategoryId()));
    }

    @Test
    @DisplayName("按标签筛选：只返回带该标签的文章")
    void filtersByTag() {
        Long id = articleService.create(new ArticleService.ArticleCommand(
                "带标签的文章", null, null, null, "x", null, 0, false, List.of(3L), null));

        PageResult<ArticleService.ArticleSummary> result = articleService.page(
                new PageQuery(), new ArticleService.ArticleQuery(null, 3L, null, null), false);

        assertThat(result.list()).extracting(ArticleService.ArticleSummary::id).contains(id);
    }

    @Test
    @DisplayName("删除文章时一并清掉标签关联")
    void deletesTagLinks() {
        Long id = articleService.create(new ArticleService.ArticleCommand(
                "待删除", null, null, null, "x", null, 0, false, List.of(2L), null));
        assertThat(articleTagMapper.selectTagIds(id)).containsExactly(2L);

        articleService.delete(id);

        assertThat(articleTagMapper.selectTagIds(id)).isEmpty();
        assertThatThrownBy(() -> articleService.detailById(id))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("文章不存在");
    }

    @Test
    @DisplayName("访客视角：只返回已发布，传入 status=0 也偷看不到草稿")
    void anonymousOnlySeesPublished() {
        Long draftId = createDraft("访客不可见的草稿");

        PageResult<ArticleService.ArticleSummary> asVisitor = articleService.page(
                new PageQuery(), new ArticleService.ArticleQuery(null, null, null, 0), true);

        assertThat(asVisitor.list())
                .extracting(ArticleService.ArticleSummary::id)
                .doesNotContain(draftId);
        assertThat(asVisitor.list()).allMatch(item -> item.status() == 1);
    }

    @Test
    @DisplayName("访客按 slug 读草稿返回 404，登录后能读到")
    void anonymousCannotReadDraftBySlug() {
        Long id = createDraft("未发布草稿");
        String slug = articleService.detailById(id).slug();

        assertThatThrownBy(() -> articleService.detailBySlug(slug, true))
                .isInstanceOfSatisfying(BizException.class,
                        e -> assertThat(e.getCode()).isEqualTo(404));

        assertThat(articleService.detailBySlug(slug, false).id()).isEqualTo(id);
    }
}
