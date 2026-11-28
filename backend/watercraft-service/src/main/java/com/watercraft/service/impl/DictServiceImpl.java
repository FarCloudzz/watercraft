package com.watercraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.watercraft.dao.entity.SysDictItem;
import com.watercraft.dao.mapper.SysDictItemMapper;
import com.watercraft.service.DictService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class DictServiceImpl implements DictService {

    private final SysDictItemMapper dictItemMapper;

    public DictServiceImpl(SysDictItemMapper dictItemMapper) {
        this.dictItemMapper = dictItemMapper;
    }

    @Override
    public List<DictItemVo> listByType(String typeCode) {
        if (!StringUtils.hasText(typeCode)) {
            return List.of();
        }
        return dictItemMapper.selectList(new LambdaQueryWrapper<SysDictItem>()
                        .eq(SysDictItem::getTypeCode, typeCode.trim())
                        .orderByAsc(SysDictItem::getSort)
                        .orderByAsc(SysDictItem::getId))
                .stream()
                .map(item -> new DictItemVo(
                        item.getItemLabel(),
                        item.getItemValue(),
                        item.getSort(),
                        item.getCssClass()))
                .toList();
    }
}
