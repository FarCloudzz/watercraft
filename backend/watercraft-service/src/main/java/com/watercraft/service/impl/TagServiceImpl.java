package com.watercraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.watercraft.common.exception.BizException;
import com.watercraft.common.result.ErrorCode;
import com.watercraft.dao.entity.BlogTag;
import com.watercraft.dao.mapper.BlogTagMapper;
import com.watercraft.service.TagService;
import com.watercraft.service.support.SlugUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class TagServiceImpl implements TagService {

    private static final int SLUG_MAX = 64;

    private final BlogTagMapper tagMapper;

    public TagServiceImpl(BlogTagMapper tagMapper) {
        this.tagMapper = tagMapper;
    }

    @Override
    public List<TagVo> list() {
        return tagMapper.selectWithArticleCount().stream()
                .map(row -> new TagVo(row.getId(), row.getName(), row.getSlug(), row.getArticleCount()))
                .toList();
    }

    @Override
    @Transactional
    public Long create(TagCommand command) {
        BlogTag entity = new BlogTag();
        apply(entity, command, null);
        try {
            tagMapper.insert(entity);
        } catch (DuplicateKeyException e) {
            throw BizException.of(ErrorCode.DUPLICATE_SLUG, "该 slug 已被占用：" + entity.getSlug());
        }
        return entity.getId();
    }

    @Override
    @Transactional
    public void update(Long id, TagCommand command) {
        if (tagMapper.selectById(id) == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "标签不存在");
        }
        BlogTag patch = new BlogTag();
        patch.setId(id);
        apply(patch, command, id);
        try {
            tagMapper.updateById(patch);
        } catch (DuplicateKeyException e) {
            throw BizException.of(ErrorCode.DUPLICATE_SLUG, "该 slug 已被占用：" + patch.getSlug());
        }
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (tagMapper.selectById(id) == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "标签不存在");
        }

        long articles = tagMapper.countArticles(id);
        if (articles > 0) {
            throw new BizException(400, "该标签还被 " + articles + " 篇文章使用，请先解除关联");
        }

        tagMapper.deleteById(id);
    }

    private void apply(BlogTag target, TagCommand command, Long selfId) {
        if (command == null || !StringUtils.hasText(command.name())) {
            throw new BizException(400, "标签名称不能为空");
        }

        String slug = StringUtils.hasText(command.slug())
                ? command.slug().trim().toLowerCase()
                : SlugUtils.fromTitle(command.name(), SLUG_MAX);
        if (!StringUtils.hasText(slug)) {
            throw new BizException(400, "无法从名称生成 slug，请手动填写");
        }
        ensureSlugUnique(slug, selfId);

        target.setName(command.name().trim());
        target.setSlug(slug);
    }

    private void ensureSlugUnique(String slug, Long selfId) {
        LambdaQueryWrapper<BlogTag> wrapper = new LambdaQueryWrapper<BlogTag>()
                .eq(BlogTag::getSlug, slug);
        if (selfId != null) {
            wrapper.ne(BlogTag::getId, selfId);
        }
        Long count = tagMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw BizException.of(ErrorCode.DUPLICATE_SLUG, "该 slug 已被占用：" + slug);
        }
    }
}
