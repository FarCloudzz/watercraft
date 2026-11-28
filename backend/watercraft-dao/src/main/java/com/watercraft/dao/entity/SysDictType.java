package com.watercraft.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/** 字典类型。对应表 {@code sys_dict_type}。 */
@Data
@TableName("sys_dict_type")
public class SysDictType {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 类型编码，唯一 */
    private String typeCode;

    private String typeName;

    private String remark;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    private Integer isDeleted;
}
