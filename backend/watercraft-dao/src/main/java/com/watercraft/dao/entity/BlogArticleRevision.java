package com.watercraft.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 文章的历史版本。对应表 {@code blog_article_revision}。
 *
 * <p>和词条的历史相比多存了 {@code title} / {@code summary}：
 * 文章改标题比词条常见，只存正文会让「改标题」在历史里看不见。
 */
@Data
@TableName("blog_article_revision")
public class BlogArticleRevision {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long articleId;

    private Integer version;

    private String title;

    private String summary;

    private String contentMd;

    private String contentHtml;

    /** 这一版的编辑者 */
    private Long editorId;

    /** 提交说明，可空 */
    private String remark;

    private OffsetDateTime createdAt;
}
