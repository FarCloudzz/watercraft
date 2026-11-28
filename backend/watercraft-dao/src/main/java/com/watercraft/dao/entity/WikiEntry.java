package com.watercraft.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * Wiki 词条。对应表 {@code wiki_entry}。
 *
 * <p>{@code keyword} 是词条的对外标识（唯一索引 {@code lower(keyword)}），
 * 中文词条直接用中文当路径，和文章的 slug 一致。
 *
 * <p>{@code content_html} 是服务端渲染 + 消毒后的结果，读接口直接返回。
 * {@code @Version} 用于乐观锁：并发编辑时第二次提交会拿到 409。
 */
@Data
@TableName("wiki_entry")
public class WikiEntry {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String keyword;

    /** 分类：caritas / period，见 {@code WikiCategory} */
    private String category;

    private String title;

    private String contentMd;

    private String contentHtml;

    /** 最后一位编辑者 */
    private Long authorId;

    /** 0 草稿 / 1 已发布 */
    private Integer status;

    @Version
    private Integer version;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    private Integer isDeleted;
}
