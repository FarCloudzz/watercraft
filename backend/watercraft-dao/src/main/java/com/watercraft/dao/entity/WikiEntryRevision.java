package com.watercraft.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 词条的历史版本。对应表 {@code wiki_entry_revision}。
 *
 * <p>每次保存且正文有变化时插一条快照（不只是版本号 +1）。
 * {@code (entry_id, version)} 上有唯一索引，保证版本号不重。
 */
@Data
@TableName("wiki_entry_revision")
public class WikiEntryRevision {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long entryId;

    private Integer version;

    private String contentMd;

    private String contentHtml;

    /** 这一版的编辑者 */
    private Long editorId;

    /** 提交说明，可空 */
    private String remark;

    private OffsetDateTime createdAt;
}
