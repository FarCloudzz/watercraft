package com.watercraft.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.watercraft.dao.handler.JsonbStringTypeHandler;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 作品。对应表 {@code work_item}。
 *
 * <p>{@code tech} 是 jsonb 字符串数组（技术栈），用 {@link JsonbStringTypeHandler} 读写。
 * {@code sort} 小的排前面，相同再按 id 倒序 —— 手动调顺序比按时间排更符合"作品集"的用法。
 */
@Data
@TableName(value = "work_item", autoResultMap = true)
public class WorkItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String summary;

    private String coverUrl;

    private String contentMd;

    /** JSON 数组字符串，形如 ["Vue 3","Spring Boot"] */
    @TableField(typeHandler = JsonbStringTypeHandler.class)
    private String tech;

    private String repoUrl;

    private String demoUrl;

    /** 小的排前面 */
    private Integer sort;

    /** 0 隐藏 / 1 展示 */
    private Integer status;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    private Integer isDeleted;
}
