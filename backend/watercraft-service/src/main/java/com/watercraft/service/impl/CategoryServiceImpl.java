package com.watercraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.watercraft.common.exception.BizException;
import com.watercraft.common.result.ErrorCode;
import com.watercraft.dao.entity.BlogCategory;
import com.watercraft.dao.mapper.BlogCategoryMapper;
import com.watercraft.service.CategoryService;
import com.watercraft.service.support.SlugUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class CategoryServiceImpl implements CategoryService {

    private static final long ROOT_ID = 0L;
    private static final int SLUG_MAX = 64;

    private final BlogCategoryMapper categoryMapper;

    public CategoryServiceImpl(BlogCategoryMapper categoryMapper) {
        this.categoryMapper = categoryMapper;
    }

    @Override
    public List<CategoryNode> tree() {
        List<BlogCategory> rows = categoryMapper.selectList(new LambdaQueryWrapper<BlogCategory>()
                .orderByAsc(BlogCategory::getSort)
                .orderByAsc(BlogCategory::getId));

        Map<Long, List<BlogCategory>> byParent = rows.stream()
                .collect(Collectors.groupingBy(
                        row -> row.getParentId() == null ? ROOT_ID : row.getParentId()));

        return buildChildren(ROOT_ID, byParent);
    }

    @Override
    public List<CategoryNode> flat() {
        return categoryMapper.selectList(new LambdaQueryWrapper<BlogCategory>()
                        .orderByAsc(BlogCategory::getSort)
                        .orderByAsc(BlogCategory::getId))
                .stream()
                .map(row -> toNode(row, List.of()))
                .toList();
    }

    @Override
    public CategoryNode detail(Long id) {
        BlogCategory category = categoryMapper.selectById(id);
        if (category == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "分类不存在");
        }
        return toNode(category, List.of());
    }

    @Override
    @Transactional
    public Long create(CategoryCommand command) {
        BlogCategory entity = new BlogCategory();
        apply(entity, command, null);
        try {
            categoryMapper.insert(entity);
        } catch (DuplicateKeyException e) {
            throw BizException.of(ErrorCode.DUPLICATE_SLUG, "该 slug 已被占用：" + entity.getSlug());
        }
        return entity.getId();
    }

    @Override
    @Transactional
    public void update(Long id, CategoryCommand command) {
        BlogCategory existing = categoryMapper.selectById(id);
        if (existing == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "分类不存在");
        }
        if (Objects.equals(id, command.parentId())) {
            throw new BizException(400, "不能把自己设为自己的父分类");
        }

        BlogCategory patch = new BlogCategory();
        patch.setId(id);
        apply(patch, command, id);
        try {
            categoryMapper.updateById(patch);
        } catch (DuplicateKeyException e) {
            throw BizException.of(ErrorCode.DUPLICATE_SLUG, "该 slug 已被占用：" + patch.getSlug());
        }
    }

    @Override
    @Transactional
    public void delete(Long id) {
        BlogCategory existing = categoryMapper.selectById(id);
        if (existing == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "分类不存在");
        }

        Long children = categoryMapper.selectCount(
                new LambdaQueryWrapper<BlogCategory>().eq(BlogCategory::getParentId, id));
        if (children != null && children > 0) {
            throw new BizException(400, "该分类下还有 " + children + " 个子分类，请先删除子分类");
        }

        // 无物理外键：删之前必须自己查引用
        long articles = categoryMapper.countArticles(id);
        if (articles > 0) {
            throw new BizException(400, "该分类下还有 " + articles + " 篇文章，请先移走或删除文章");
        }

        categoryMapper.deleteById(id);
    }

    private void apply(BlogCategory target, CategoryCommand command, Long selfId) {
        if (command == null || !StringUtils.hasText(command.name())) {
            throw new BizException(400, "分类名称不能为空");
        }

        long parentId = command.parentId() == null ? ROOT_ID : command.parentId();
        if (parentId != ROOT_ID) {
            if (categoryMapper.selectById(parentId) == null) {
                throw new BizException(400, "父分类不存在");
            }
        }

        String slug = StringUtils.hasText(command.slug())
                ? command.slug().trim().toLowerCase()
                : SlugUtils.fromTitle(command.name(), SLUG_MAX);
        if (!StringUtils.hasText(slug)) {
            throw new BizException(400, "无法从名称生成 slug，请手动填写");
        }
        ensureSlugUnique(slug, selfId);

        target.setParentId(parentId);
        target.setName(command.name().trim());
        target.setSlug(slug);
        target.setDescription(trimToNull(command.description()));
        target.setSort(command.sort() == null ? 0 : command.sort());
    }

    private void ensureSlugUnique(String slug, Long selfId) {
        LambdaQueryWrapper<BlogCategory> wrapper = new LambdaQueryWrapper<BlogCategory>()
                .eq(BlogCategory::getSlug, slug);
        if (selfId != null) {
            wrapper.ne(BlogCategory::getId, selfId);
        }
        Long count = categoryMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw BizException.of(ErrorCode.DUPLICATE_SLUG, "该 slug 已被占用：" + slug);
        }
    }

    private List<CategoryNode> buildChildren(Long parentId, Map<Long, List<BlogCategory>> byParent) {
        List<BlogCategory> children = byParent.get(parentId);
        if (children == null || children.isEmpty()) {
            return List.of();
        }
        List<CategoryNode> nodes = new ArrayList<>(children.size());
        for (BlogCategory child : children) {
            nodes.add(toNode(child, buildChildren(child.getId(), byParent)));
        }
        return nodes;
    }

    private static CategoryNode toNode(BlogCategory row, List<CategoryNode> children) {
        return new CategoryNode(
                row.getId(),
                row.getParentId(),
                row.getName(),
                row.getSlug(),
                row.getDescription(),
                row.getSort(),
                children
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
