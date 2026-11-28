package com.watercraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;
import com.watercraft.dao.entity.SysLoginLog;
import com.watercraft.dao.entity.SysOperLog;
import com.watercraft.dao.mapper.SysLoginLogMapper;
import com.watercraft.dao.mapper.SysOperLogMapper;
import com.watercraft.service.LogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Service
public class LogServiceImpl implements LogService {

    private final SysLoginLogMapper loginLogMapper;
    private final SysOperLogMapper operLogMapper;

    public LogServiceImpl(SysLoginLogMapper loginLogMapper, SysOperLogMapper operLogMapper) {
        this.loginLogMapper = loginLogMapper;
        this.operLogMapper = operLogMapper;
    }

    @Override
    public PageResult<LoginLogRow> pageLogin(PageQuery pageQuery, String username, Boolean success) {
        LambdaQueryWrapper<SysLoginLog> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(username)) {
            wrapper.like(SysLoginLog::getUsername, username.trim());
        }
        if (success != null) {
            wrapper.eq(SysLoginLog::getSuccess, success);
        }
        wrapper.orderByDesc(SysLoginLog::getId);

        Page<SysLoginLog> page = new Page<>(pageQuery.getPageNum(), pageQuery.getPageSize());
        IPage<SysLoginLog> result = loginLogMapper.selectPage(page, wrapper);

        List<LoginLogRow> list = new ArrayList<>(result.getRecords().size());
        for (SysLoginLog row : result.getRecords()) {
            list.add(new LoginLogRow(row.getId(), row.getUserId(), row.getUsername(), row.getIp(),
                    row.getUserAgent(), Boolean.TRUE.equals(row.getSuccess()), row.getMessage(),
                    row.getCreatedAt()));
        }
        return PageResult.of(list, result.getTotal());
    }

    @Override
    public PageResult<OperLogRow> pageOper(PageQuery pageQuery, String username, String module) {
        LambdaQueryWrapper<SysOperLog> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(username)) {
            wrapper.like(SysOperLog::getUsername, username.trim());
        }
        if (StringUtils.hasText(module)) {
            wrapper.like(SysOperLog::getModule, module.trim());
        }
        wrapper.orderByDesc(SysOperLog::getId);

        Page<SysOperLog> page = new Page<>(pageQuery.getPageNum(), pageQuery.getPageSize());
        IPage<SysOperLog> result = operLogMapper.selectPage(page, wrapper);

        List<OperLogRow> list = new ArrayList<>(result.getRecords().size());
        for (SysOperLog row : result.getRecords()) {
            list.add(new OperLogRow(row.getId(), row.getUserId(), row.getUsername(), row.getModule(),
                    row.getAction(), row.getMethod(), row.getUri(), row.getCostMs(),
                    Boolean.TRUE.equals(row.getSuccess()), row.getIp(), row.getCreatedAt()));
        }
        return PageResult.of(list, result.getTotal());
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(OperLogEntry entry) {
        SysOperLog row = new SysOperLog();
        row.setUserId(entry.userId());
        row.setUsername(entry.username());
        row.setModule(entry.module());
        row.setAction(entry.action());
        row.setMethod(entry.method());
        row.setUri(entry.uri());
        row.setParams(entry.params());
        row.setCostMs(entry.costMs());
        row.setSuccess(entry.success());
        row.setIp(entry.ip());
        operLogMapper.insert(row);
    }
}
