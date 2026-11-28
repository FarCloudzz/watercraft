package com.watercraft.service;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * 站点主人资料（关于页）。
 *
 * <p>表里只有一行。{@code socials} 是 jsonb 对象（键值对，如 github → 链接），
 * 保持和已有数据的形状一致。
 */
public interface ProfileService {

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
            OffsetDateTime updatedAt
    ) {
    }

    record ProfileCommand(
            String displayName,
            String headline,
            String avatarUrl,
            String bioMd,
            String resumeMd,
            Map<String, String> socials
    ) {
    }

    ProfileView get();

    void update(ProfileCommand command);
}
