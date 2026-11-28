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
import com.watercraft.dao.entity.LifeMoment;
import com.watercraft.dao.mapper.LifeMomentMapper;
import com.watercraft.service.LifeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Service
public class LifeServiceImpl implements LifeService {

    private static final int TITLE_MAX = 200;

    private final LifeMomentMapper momentMapper;
    private final ObjectMapper objectMapper;

    public LifeServiceImpl(LifeMomentMapper momentMapper, ObjectMapper objectMapper) {
        this.momentMapper = momentMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public PageResult<MomentSummary> page(PageQuery pageQuery) {
        LambdaQueryWrapper<LifeMoment> wrapper = new LambdaQueryWrapper<>();
        // 发生时间优先；没有发生时间的用创建时间兜底，避免补录的旧照片排到最前面
        wrapper.last("order by coalesce(taken_at, created_at) desc, id desc");

        Page<LifeMoment> page = new Page<>(pageQuery.getPageNum(), pageQuery.getPageSize());
        IPage<LifeMoment> result = momentMapper.selectPage(page, wrapper);

        List<MomentSummary> list = new ArrayList<>(result.getRecords().size());
        for (LifeMoment moment : result.getRecords()) {
            List<String> images = parseImages(moment.getImages());
            list.add(new MomentSummary(
                    moment.getId(),
                    moment.getTitle(),
                    moment.getMood(),
                    moment.getLocation(),
                    images.isEmpty() ? null : images.get(0),
                    images.size(),
                    moment.getTakenAt(),
                    moment.getCreatedAt()
            ));
        }
        return PageResult.of(list, result.getTotal());
    }

    @Override
    public MomentDetail detail(Long id) {
        LifeMoment moment = momentMapper.selectById(id);
        if (moment == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "生活记录不存在");
        }
        return toDetail(moment);
    }

    @Override
    @Transactional
    public Long create(MomentCommand command) {
        LifeMoment entity = new LifeMoment();
        apply(entity, command);
        momentMapper.insert(entity);
        return entity.getId();
    }

    @Override
    @Transactional
    public void update(Long id, MomentCommand command) {
        LifeMoment existing = momentMapper.selectById(id);
        if (existing == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "生活记录不存在");
        }
        LifeMoment patch = new LifeMoment();
        patch.setId(id);
        apply(patch, command);
        momentMapper.updateById(patch);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (momentMapper.selectById(id) == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "生活记录不存在");
        }
        momentMapper.update(null, new LambdaUpdateWrapper<LifeMoment>()
                .eq(LifeMoment::getId, id)
                .set(LifeMoment::getIsDeleted, 1));
    }

    // ---------------------------------------------------------------- 内部

    private void apply(LifeMoment target, MomentCommand command) {
        if (StringUtils.hasText(command.title()) && command.title().trim().length() > TITLE_MAX) {
            throw new BizException(400, "标题最多 " + TITLE_MAX + " 个字符");
        }
        target.setTitle(trimToNull(command.title()));
        target.setContentMd(command.contentMd() == null ? "" : command.contentMd());
        target.setImages(writeImages(command.images()));
        target.setMood(trimToNull(command.mood()));
        target.setLocation(trimToNull(command.location()));
        target.setTakenAt(command.takenAt());
    }

    private MomentDetail toDetail(LifeMoment moment) {
        return new MomentDetail(
                moment.getId(),
                moment.getTitle(),
                moment.getContentMd(),
                parseImages(moment.getImages()),
                moment.getMood(),
                moment.getLocation(),
                moment.getTakenAt(),
                moment.getCreatedAt(),
                moment.getUpdatedAt()
        );
    }

    /** jsonb 列在实体里是 String，这里统一转成 List<String> */
    private List<String> parseImages(String json) {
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

    private String writeImages(List<String> images) {
        List<String> clean = images == null
                ? List.of()
                : images.stream().filter(StringUtils::hasText).map(String::trim).toList();
        try {
            return objectMapper.writeValueAsString(clean);
        } catch (Exception e) {
            throw new BizException(400, "图片列表格式不正确");
        }
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
