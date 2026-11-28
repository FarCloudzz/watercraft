package com.watercraft.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/** 字典项。对应表 {@code sys_dict_item}。 */
@Data
@TableName("sys_dict_item")
public class SysDictItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String typeCode;

    private String itemLabel;

    private String itemValue;

    private Integer sort;

    /** 前端标签颜色：primary / success / warning / danger / info */
    private String cssClass;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    private Integer isDeleted;
}
