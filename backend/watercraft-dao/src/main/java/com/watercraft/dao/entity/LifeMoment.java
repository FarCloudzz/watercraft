package com.watercraft.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.watercraft.dao.handler.JsonbStringTypeHandler;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 生活记录（一条"碎片"）。对应表 {@code life_moment}。
 *
 * <p>没有状态字段：写进这张表的都是要展示的。
 * {@code images} 是 jsonb 数组，这里以 JSON 字符串接住，见 {@link JsonbStringTypeHandler}。
 */
@Data
@TableName(value = "life_moment", autoResultMap = true)
public class LifeMoment {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String contentMd;

    /** JSON 数组字符串，形如 ["/uploads/a.jpg"] */
    @TableField(typeHandler = JsonbStringTypeHandler.class)
    private String images;

    /** 心情，一个词 */
    private String mood;

    private String location;

    /** 发生时间（可以补录旧照片，所以和 created_at 分开） */
    private OffsetDateTime takenAt;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    private Integer isDeleted;
}
