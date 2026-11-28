package com.watercraft.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 博客标签。对应表 {@code blog_tag}。
 *
 * <p>注意：这张表**没有 is_deleted**（V1 建表时就这么定的），所以删除是真删。
 * 删除前要检查 {@code blog_article_tag} 里是否还有引用。
 */
@Data
@TableName("blog_tag")
public class BlogTag {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String slug;

    private OffsetDateTime createdAt;
}
