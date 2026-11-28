package com.watercraft.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/** 上传文件。对应表 {@code sys_file}（无软删除）。 */
@Data
@TableName("sys_file")
public class SysFile {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String originalName;

    /** 相对磁盘路径，如 2026/11/ab/<sha256>.png */
    private String storedPath;

    /** 对外访问 URL，如 /api/uploads/2026/11/ab/<sha256>.png */
    private String url;

    private String mime;

    private Long fileSize;

    /** 内容哈希，用于去重 */
    private String sha256;

    private Long uploaderId;

    private OffsetDateTime createdAt;
}
