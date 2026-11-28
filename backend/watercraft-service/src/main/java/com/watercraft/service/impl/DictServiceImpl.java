package com.watercraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.watercraft.common.exception.BizException;
import com.watercraft.common.result.ErrorCode;
import com.watercraft.dao.entity.SysDictItem;
import com.watercraft.dao.entity.SysDictType;
import com.watercraft.dao.mapper.SysDictItemMapper;
import com.watercraft.dao.mapper.SysDictTypeMapper;
import com.watercraft.service.DictService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Service
public class DictServiceImpl implements DictService {

    private final SysDictItemMapper dictItemMapper;
    private final SysDictTypeMapper dictTypeMapper;

    public DictServiceImpl(SysDictItemMapper dictItemMapper, SysDictTypeMapper dictTypeMapper) {
        this.dictItemMapper = dictItemMapper;
        this.dictTypeMapper = dictTypeMapper;
    }

    // ---------------------------------------------------------------- 前台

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

    // ---------------------------------------------------------------- 后台：类型

    @Override
    public List<DictTypeRow> listTypes() {
        List<SysDictType> types = dictTypeMapper.selectList(
                new LambdaQueryWrapper<SysDictType>().orderByAsc(SysDictType::getTypeCode));
        List<DictTypeRow> rows = new ArrayList<>(types.size());
        for (SysDictType type : types) {
            Long count = dictItemMapper.selectCount(
                    new LambdaQueryWrapper<SysDictItem>().eq(SysDictItem::getTypeCode, type.getTypeCode()));
            rows.add(new DictTypeRow(type.getId(), type.getTypeCode(), type.getTypeName(),
                    type.getRemark(), count == null ? 0 : count));
        }
        return rows;
    }

    @Override
    @Transactional
    public Long createType(DictTypeCommand command) {
        if (!StringUtils.hasText(command.typeCode()) || !StringUtils.hasText(command.typeName())) {
            throw new BizException(400, "类型编码与名称都不能为空");
        }
        SysDictType entity = new SysDictType();
        entity.setTypeCode(command.typeCode().trim());
        entity.setTypeName(command.typeName().trim());
        entity.setRemark(trimToNull(command.remark()));
        try {
            dictTypeMapper.insert(entity);
        } catch (DuplicateKeyException e) {
            throw new BizException(409, "类型编码已存在：" + entity.getTypeCode());
        }
        return entity.getId();
    }

    @Override
    @Transactional
    public void updateType(Long id, DictTypeCommand command) {
        SysDictType existing = dictTypeMapper.selectById(id);
        if (existing == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "字典类型不存在");
        }
        SysDictType patch = new SysDictType();
        patch.setId(id);
        patch.setTypeName(command.typeName() == null ? existing.getTypeName() : command.typeName().trim());
        patch.setRemark(trimToNull(command.remark()));
        try {
            dictTypeMapper.updateById(patch);
        } catch (DuplicateKeyException e) {
            throw new BizException(409, "类型编码已存在");
        }
    }

    @Override
    @Transactional
    public void deleteType(Long id) {
        SysDictType existing = dictTypeMapper.selectById(id);
        if (existing == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "字典类型不存在");
        }
        // 连条目一起软删，避免留下孤儿数据
        dictItemMapper.update(null, new LambdaUpdateWrapper<SysDictItem>()
                .eq(SysDictItem::getTypeCode, existing.getTypeCode())
                .set(SysDictItem::getIsDeleted, 1));
        dictTypeMapper.update(null, new LambdaUpdateWrapper<SysDictType>()
                .eq(SysDictType::getId, id)
                .set(SysDictType::getIsDeleted, 1));
    }

    // ---------------------------------------------------------------- 后台：条目

    @Override
    public List<DictItemRow> listItems(String typeCode) {
        if (!StringUtils.hasText(typeCode)) {
            return List.of();
        }
        return dictItemMapper.selectList(new LambdaQueryWrapper<SysDictItem>()
                        .eq(SysDictItem::getTypeCode, typeCode.trim())
                        .orderByAsc(SysDictItem::getSort)
                        .orderByAsc(SysDictItem::getId))
                .stream()
                .map(item -> new DictItemRow(item.getId(), item.getTypeCode(), item.getItemLabel(),
                        item.getItemValue(), item.getSort(), item.getCssClass()))
                .toList();
    }

    @Override
    @Transactional
    public Long createItem(String typeCode, DictItemCommand command) {
        if (!StringUtils.hasText(command.label()) || !StringUtils.hasText(command.value())) {
            throw new BizException(400, "标签与值都不能为空");
        }
        SysDictItem entity = new SysDictItem();
        entity.setTypeCode(typeCode.trim());
        entity.setItemLabel(command.label().trim());
        entity.setItemValue(command.value().trim());
        entity.setSort(command.sort() == null ? 0 : command.sort());
        entity.setCssClass(trimToNull(command.cssClass()));
        dictItemMapper.insert(entity);
        return entity.getId();
    }

    @Override
    @Transactional
    public void updateItem(Long id, DictItemCommand command) {
        SysDictItem existing = dictItemMapper.selectById(id);
        if (existing == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "字典条目不存在");
        }
        SysDictItem patch = new SysDictItem();
        patch.setId(id);
        if (StringUtils.hasText(command.label())) {
            patch.setItemLabel(command.label().trim());
        }
        if (StringUtils.hasText(command.value())) {
            patch.setItemValue(command.value().trim());
        }
        patch.setSort(command.sort() == null ? existing.getSort() : command.sort());
        patch.setCssClass(trimToNull(command.cssClass()));
        dictItemMapper.updateById(patch);
    }

    @Override
    @Transactional
    public void deleteItem(Long id) {
        if (dictItemMapper.selectById(id) == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "字典条目不存在");
        }
        dictItemMapper.update(null, new LambdaUpdateWrapper<SysDictItem>()
                .eq(SysDictItem::getId, id)
                .set(SysDictItem::getIsDeleted, 1));
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
