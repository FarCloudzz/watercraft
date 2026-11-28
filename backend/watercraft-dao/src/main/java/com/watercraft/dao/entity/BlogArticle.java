package com.watercraft.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 博客文章。对应表 {@code blog_article}。
 *
 * <p>{@code @Version} 是乐观锁的开关：MyBatis-Plus 会把 {@code version} 加进
 * UPDATE 的 WHERE 条件，并把新值写回。更新影响行数为 0 时由 Service 抛 409。
 *
 * <p>注意这张表**没有 author_id**：单人博客，作者就是 site_profile 里的那个人。
 */
@Data
@TableName("blog_article")
public class BlogArticle {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String slug;

    private String summary;

    private String coverUrl;

    /** Markdown 原文 */
    private String contentMd;

    /** 服务端渲染 + 消毒后的 HTML，读接口直接返回 */
    private String contentHtml;

    private Long categoryId;

    /**
     * 原作者（从外部导入的内容才有）。
     *
     * <p>迁移自 forcaritas.article 的都是他人的知乎回答，必须保留署名。
     */
    private String sourceAuthor;

    /** 原文链接（从外部导入的内容才有） */
    private String sourceUrl;

    /** 0 草稿 / 1 已发布 / 2 已归档 */
    private Integer status;

    private Boolean isTop;

    private Long viewCount;

    private OffsetDateTime publishedAt;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    private Integer isDeleted;

    @Version
    private Integer version;
}
