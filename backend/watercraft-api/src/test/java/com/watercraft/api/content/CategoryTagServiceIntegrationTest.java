package com.watercraft.api.content;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.watercraft.common.exception.BizException;
import com.watercraft.dao.entity.BlogCategory;
import com.watercraft.dao.entity.BlogTag;
import com.watercraft.dao.mapper.BlogCategoryMapper;
import com.watercraft.dao.mapper.BlogTagMapper;
import com.watercraft.service.CategoryService;
import com.watercraft.service.TagService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 分类 / 标签的业务规则测试。
 *
 * <p>跑在独立的 {@code watercraft_test} 库上；类级 {@code @Transactional} 保证每个用例结束后回滚，
 * 库里永远只有迁移种子数据。
 */
@SpringBootTest
@ActiveProfiles({"local", "test"})
@Transactional
class CategoryTagServiceIntegrationTest {

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private TagService tagService;

    @Autowired
    private BlogCategoryMapper categoryMapper;

    @Autowired
    private BlogTagMapper tagMapper;

    @Test
    @DisplayName("分类：slug 留空时用中文名称生成")
    void createsCategoryWithChineseSlug() {
        Long id = categoryService.create(
                new CategoryService.CategoryCommand("技术笔记", null, "说明", 0L, 1));

        CategoryService.CategoryNode node = categoryService.detail(id);

        assertThat(node.name()).isEqualTo("技术笔记");
        assertThat(node.slug()).isEqualTo("技术笔记");
    }

    @Test
    @DisplayName("slug 归一化：空格与标点变连字符，大小写转小写")
    void normalizesSlug() {
        Long id = categoryService.create(
                new CategoryService.CategoryCommand("Hello World! 测试", null, null, 0L, 0));

        assertThat(categoryService.detail(id).slug()).isEqualTo("hello-world-测试");
    }

    @Test
    @DisplayName("slug 重复返回 1004")
    void rejectsDuplicateSlug() {
        // 种子里已有 slug = essay
        assertThatThrownBy(() -> categoryService.create(
                new CategoryService.CategoryCommand("随笔副本", "essay", null, 0L, 0)))
                .isInstanceOfSatisfying(BizException.class,
                        e -> assertThat(e.getCode()).isEqualTo(1004));
    }

    @Test
    @DisplayName("分类下还有文章时不允许删除")
    void rejectsDeleteWhenCategoryHasArticles() {
        BlogCategory essay = categoryMapper.selectOne(
                new LambdaQueryWrapper<BlogCategory>().eq(BlogCategory::getSlug, "essay"));
        assertThat(essay).isNotNull();

        assertThatThrownBy(() -> categoryService.delete(essay.getId()))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("篇文章");
    }

    @Test
    @DisplayName("分类下还有子分类时不允许删除")
    void rejectsDeleteWhenCategoryHasChildren() {
        Long parentId = categoryService.create(
                new CategoryService.CategoryCommand("父分类", null, null, 0L, 0));
        categoryService.create(
                new CategoryService.CategoryCommand("子分类", null, null, parentId, 0));

        assertThatThrownBy(() -> categoryService.delete(parentId))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("子分类");
    }

    @Test
    @DisplayName("不能把自己设为自己的父分类")
    void rejectsSelfParent() {
        Long id = categoryService.create(
                new CategoryService.CategoryCommand("自引用", null, null, 0L, 0));

        assertThatThrownBy(() -> categoryService.update(id,
                new CategoryService.CategoryCommand("自引用", null, null, id, 0)))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("父分类");
    }

    @Test
    @DisplayName("标签：新建后出现在列表里，文章数为 0，删掉后查不到")
    void tagLifecycle() {
        Long id = tagService.create(new TagService.TagCommand("Spring Cloud", null));

        TagService.TagVo created = tagService.list().stream()
                .filter(tag -> tag.id().equals(id))
                .findFirst()
                .orElseThrow();
        assertThat(created.slug()).isEqualTo("spring-cloud");
        assertThat(created.articleCount()).isZero();

        assertThatCode(() -> tagService.delete(id)).doesNotThrowAnyException();
        assertThat(tagMapper.selectById(id)).isNull();
    }

    @Test
    @DisplayName("标签还被文章引用时不允许删除")
    void rejectsDeleteWhenTagInUse() {
        BlogTag used = tagMapper.selectOne(
                new LambdaQueryWrapper<BlogTag>().eq(BlogTag::getSlug, "vue"));
        assertThat(used).isNotNull();

        assertThatThrownBy(() -> tagService.delete(used.getId()))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("篇文章");
    }

    @Test
    @DisplayName("分类树能正确构建层级")
    void buildsCategoryTree() {
        Long parentId = categoryService.create(
                new CategoryService.CategoryCommand("树根", null, null, 0L, 99));
        categoryService.create(
                new CategoryService.CategoryCommand("树叶", null, null, parentId, 0));

        CategoryService.CategoryNode root = categoryService.tree().stream()
                .filter(node -> node.id().equals(parentId))
                .findFirst()
                .orElseThrow();

        assertThat(root.children()).hasSize(1);
        assertThat(root.children().get(0).name()).isEqualTo("树叶");
    }
}
