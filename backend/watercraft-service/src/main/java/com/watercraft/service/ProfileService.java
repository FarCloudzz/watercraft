package com.watercraft.service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * 站点主人资料（关于页）。
 *
 * <p>表里只有一行。{@code socials} 是 jsonb 对象（键值对，如 github → 链接），
 * {@code timeline} 是 jsonb 数组（经历），两者都保持和已有数据的形状一致。
 */
public interface ProfileService {

    /** 一段经历。页面上渲染成带时间轴的一条 */
    record TimelineItem(
            String period,
            String role,
            String org,
            List<String> points,
            List<String> tags
    ) {
    }

    record ProfileView(
            String displayName,
            String headline,
            String avatarUrl,
            String bioMd,
            /** 服务端渲染并消毒后的 bio */
            String bioHtml,
            String resumeMd,
            /** 服务端渲染并消毒后的简历 */
            String resumeHtml,
            Map<String, String> socials,
            List<TimelineItem> timeline,
            /** 图集图片地址 */
            List<String> gallery,
            OffsetDateTime updatedAt
    ) {
    }

    record ProfileCommand(
            String displayName,
            String headline,
            String avatarUrl,
            String bioMd,
            String resumeMd,
            Map<String, String> socials,
            List<TimelineItem> timeline,
            List<String> gallery
    ) {
    }

    ProfileView get();

    void update(ProfileCommand command);
}
