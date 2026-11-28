package com.watercraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.watercraft.common.exception.BizException;
import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.ErrorCode;
import com.watercraft.common.result.PageResult;
import com.watercraft.dao.entity.WorkItem;
import com.watercraft.dao.mapper.WorkItemMapper;
import com.watercraft.service.WorkService;
import com.watercraft.service.markdown.HtmlSanitizer;
import com.watercraft.service.markdown.MarkdownRenderer;
import com.watercraft.service.support.HtmlTitleUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Service
public class WorkServiceImpl implements WorkService {

    private static final int STATUS_MAX = 1;

    private final WorkItemMapper workMapper;
    private final MarkdownRenderer markdownRenderer;
    private final HtmlSanitizer htmlSanitizer;
    private final ObjectMapper objectMapper;

    public WorkServiceImpl(WorkItemMapper workMapper,
                           MarkdownRenderer markdownRenderer,
                           HtmlSanitizer htmlSanitizer,
                           ObjectMapper objectMapper) {
        this.workMapper = workMapper;
        this.markdownRenderer = markdownRenderer;
        this.htmlSanitizer = htmlSanitizer;
        this.objectMapper = objectMapper;
    }

    @Override
    public PageResult<WorkSummary> page(PageQuery pageQuery, boolean onlyShown) {
        LambdaQueryWrapper<WorkItem> wrapper = new LambdaQueryWrapper<>();
        if (onlyShown) {
            wrapper.eq(WorkItem::getStatus, STATUS_SHOWN);
        }
        wrapper.orderByAsc(WorkItem::getSort).orderByDesc(WorkItem::getId);

        Page<WorkItem> page = new Page<>(pageQuery.getPageNum(), pageQuery.getPageSize());
        IPage<WorkItem> result = workMapper.selectPage(page, wrapper);

        List<WorkSummary> list = new ArrayList<>(result.getRecords().size());
        for (WorkItem item : result.getRecords()) {
            list.add(new WorkSummary(
                    item.getId(),
                    item.getTitle(),
                    item.getSummary(),
                    item.getCoverUrl(),
                    parseTech(item.getTech()),
                    item.getRepoUrl(),
                    item.getDemoUrl(),
                    item.getSort(),
                    item.getStatus(),
                    item.getUpdatedAt()
            ));
        }
        return PageResult.of(list, result.getTotal());
    }

    @Override
    public WorkDetail detail(Long id, boolean onlyShown) {
        WorkItem item = workMapper.selectById(id);
        if (item == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "作品不存在");
        }
        if (onlyShown && !Integer.valueOf(STATUS_SHOWN).equals(item.getStatus())) {
            throw BizException.of(ErrorCode.NOT_FOUND, "作品不存在");
        }
        // 正文只在读详情时渲染，不落库 —— 作品的正文字数少，实时渲染没有性能问题
        String html = HtmlTitleUtils.stripLeadingTitle(
                markdownRenderer.render(nullToEmpty(item.getContentMd())), item.getTitle());
        return new WorkDetail(
                item.getId(),
                item.getTitle(),
                item.getSummary(),
                item.getCoverUrl(),
                item.getContentMd(),
                html,
                parseTech(item.getTech()),
                item.getRepoUrl(),
                item.getDemoUrl(),
                item.getSort(),
                item.getStatus(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }

    @Override
    @Transactional
    public Long create(WorkCommand command) {
        WorkItem entity = new WorkItem();
        apply(entity, command);
        workMapper.insert(entity);
        return entity.getId();
    }

    @Override
    @Transactional
    public void update(Long id, WorkCommand command) {
        if (workMapper.selectById(id) == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "作品不存在");
        }
        WorkItem patch = new WorkItem();
        patch.setId(id);
        apply(patch, command);
        workMapper.updateById(patch);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (workMapper.selectById(id) == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "作品不存在");
        }
        workMapper.update(null, new LambdaUpdateWrapper<WorkItem>()
                .eq(WorkItem::getId, id)
                .set(WorkItem::getIsDeleted, 1));
    }

    // ---------------------------------------------------------------- 内部

    private void apply(WorkItem target, WorkCommand command) {
        if (!StringUtils.hasText(command.title())) {
            throw new BizException(400, "标题不能为空");
        }
        target.setTitle(command.title().trim());
        target.setSummary(trimToNull(command.summary()));
        target.setCoverUrl(trimToNull(command.coverUrl()));
        target.setContentMd(nullToEmpty(command.contentMd()));
        target.setTech(writeTech(command.tech()));
        target.setRepoUrl(trimToNull(command.repoUrl()));
        target.setDemoUrl(trimToNull(command.demoUrl()));
        target.setSort(command.sort() == null ? 0 : command.sort());

        int status = command.status() == null ? STATUS_SHOWN : command.status();
        if (status < STATUS_HIDDEN || status > STATUS_MAX) {
            throw new BizException(400, "状态只能是 0 隐藏 / 1 展示");
        }
        target.setStatus(status);
    }

    private List<String> parseTech(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (Exception e) {
            // 脏数据不该把整页拖垮
            return List.of();
        }
    }

    private String writeTech(List<String> tech) {
        List<String> clean = tech == null
                ? List.of()
                : tech.stream().filter(StringUtils::hasText).map(String::trim).toList();
        try {
            return objectMapper.writeValueAsString(clean);
        } catch (Exception e) {
            throw new BizException(400, "技术栈格式不正确");
        }
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
