package com.watercraft.dao.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/** 操作日志。对应表 {@code sys_oper_log}。 */
@Data
@TableName("sys_oper_log")
public class SysOperLog {

    private Long id;

    private Long userId;

    private String username;

    private String module;

    private String action;

    private String method;

    private String uri;

    private String params;

    private Integer costMs;

    private Boolean success;

    private String ip;

    private OffsetDateTime createdAt;
}
