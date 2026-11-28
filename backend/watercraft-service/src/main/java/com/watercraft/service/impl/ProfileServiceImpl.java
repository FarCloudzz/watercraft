package com.watercraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.watercraft.common.exception.BizException;
import com.watercraft.common.result.ErrorCode;
import com.watercraft.dao.entity.SiteProfile;
import com.watercraft.dao.mapper.SiteProfileMapper;
import com.watercraft.service.ProfileService;
import com.watercraft.service.markdown.MarkdownRenderer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProfileServiceImpl implements ProfileService {

    private static final int TIMELINE_MAX = 50;

    private final SiteProfileMapper profileMapper;
    private final MarkdownRenderer markdownRenderer;
    private final ObjectMapper objectMapper;

    public ProfileServiceImpl(SiteProfileMapper profileMapper,
                              MarkdownRenderer markdownRenderer,
                              ObjectMapper objectMapper) {
        this.profileMapper = profileMapper;
        this.markdownRenderer = markdownRenderer;
        this.objectMapper = objectMapper;
    }

    @Override
    public ProfileView get() {
        SiteProfile entity = load();
        return new ProfileView(
                entity.getDisplayName(),
                entity.getHeadline(),
                entity.getAvatarUrl(),
                entity.getBioMd(),
                markdownRenderer.render(nullToEmpty(entity.getBioMd())),
                entity.getResumeMd(),
                markdownRenderer.render(nullToEmpty(entity.getResumeMd())),
                parseSocials(entity.getSocials()),
                parseTimeline(entity.getTimeline()),
                parseGallery(entity.getGallery()),
                entity.getUpdatedAt()
        );
    }

    @Override
    @Transactional
    public void update(ProfileCommand command) {
        if (!StringUtils.hasText(command.displayName())) {
            throw new BizException(400, "显示名不能为空");
        }
        SiteProfile existing = load();

        SiteProfile patch = new SiteProfile();
        patch.setId(existing.getId());
        patch.setDisplayName(command.displayName().trim());
        patch.setHeadline(trimToNull(command.headline()));
        patch.setAvatarUrl(trimToNull(command.avatarUrl()));
        patch.setBioMd(nullToEmpty(command.bioMd()));
        patch.setResumeMd(nullToEmpty(command.resumeMd()));
        patch.setSocials(writeSocials(command.socials()));
        patch.setTimeline(writeTimeline(command.timeline()));
        patch.setGallery(writeGallery(command.gallery()));
        profileMapper.updateById(patch);
    }

    // ---------------------------------------------------------------- 内部

    /** 表里只有一行，没有就报错（初始化由迁移负责） */
    private SiteProfile load() {
        List<SiteProfile> rows = profileMapper.selectList(
                new LambdaQueryWrapper<SiteProfile>().orderByAsc(SiteProfile::getId).last("limit 1"));
        if (rows.isEmpty()) {
            throw BizException.of(ErrorCode.NOT_FOUND, "站点资料未初始化（site_profile 为空）");
        }
        return rows.get(0);
    }

    private Map<String, String> parseSocials(String json) {
        if (!StringUtils.hasText(json)) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<LinkedHashMap<String, String>>() {
            });
        } catch (Exception e) {
            return Map.of();
        }
    }

    private String writeSocials(Map<String, String> socials) {
        Map<String, String> clean = new LinkedHashMap<>();
        if (socials != null) {
            socials.forEach((key, value) -> {
                if (StringUtils.hasText(key) && StringUtils.hasText(value)) {
                    clean.put(key.trim(), value.trim());
                }
            });
        }
        return writeJson(clean, "社交链接格式不正确");
    }

    private List<String> parseGallery(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            List<String> list = objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
            return list == null ? List.of() : list;
        } catch (Exception e) {
            return List.of();
        }
    }

    private String writeGallery(List<String> gallery) {
        if (gallery == null) {
            return "[]";
        }
        List<String> clean = gallery.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .toList();
        return writeJson(clean, "图集格式不正确");
    }

    private List<TimelineItem> parseTimeline(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            List<TimelineItem> items = objectMapper.readValue(json, new TypeReference<List<TimelineItem>>() {
            });
            return items == null ? List.of() : items;
        } catch (Exception e) {
            // 脏数据不该把整页拖垮
            return List.of();
        }
    }

    private String writeTimeline(List<TimelineItem> timeline) {
        if (timeline == null) {
            return "[]";
        }
        if (timeline.size() > TIMELINE_MAX) {
            throw new BizException(400, "经历最多 " + TIMELINE_MAX + " 条");
        }
        // 只留有用字段，空段直接丢掉，避免库里堆一堆空对象
        List<TimelineItem> clean = new ArrayList<>(timeline.size());
        for (TimelineItem item : timeline) {
            if (item == null || (!StringUtils.hasText(item.period()) && !StringUtils.hasText(item.role()))) {
                continue;
            }
            clean.add(new TimelineItem(
                    trimToNull(item.period()),
                    trimToNull(item.role()),
                    trimToNull(item.org()),
                    cleanList(item.points()),
                    cleanList(item.tags())
            ));
        }
        return writeJson(clean, "经历格式不正确");
    }

    private static List<String> cleanList(List<String> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream()
                .filter(v -> v != null && !v.isBlank())
                .map(String::trim)
                .toList();
    }

    private String writeJson(Object value, String errorMessage) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new BizException(400, errorMessage);
        }
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
