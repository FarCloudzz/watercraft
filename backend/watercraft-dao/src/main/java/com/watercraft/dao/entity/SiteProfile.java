package com.watercraft.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.watercraft.dao.handler.JsonbStringTypeHandler;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 站点主人资料（关于页）。对应表 {@code site_profile}，只有一行。
 *
 * <p>{@code socials} 是 jsonb 对象，这里以 JSON 字符串接住。
 */
@Data
@TableName(value = "site_profile", autoResultMap = true)
public class SiteProfile {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String displayName;

    /** 一句话副标题 */
    private String headline;

    private String avatarUrl;

    private String bioMd;

    /** 简历/经历，Markdown */
    private String resumeMd;

    /** JSON 对象字符串，如 {"github":"https://..."} */
    @TableField(typeHandler = JsonbStringTypeHandler.class)
    private String socials;

    /** JSON 数组字符串：[{period, role, org, points[], tags[]}] */
    @TableField(typeHandler = JsonbStringTypeHandler.class)
    private String timeline;

    /** JSON 字符串数组：图集图片地址 */
    @TableField(typeHandler = JsonbStringTypeHandler.class)
    private String gallery;

    private OffsetDateTime updatedAt;
}
