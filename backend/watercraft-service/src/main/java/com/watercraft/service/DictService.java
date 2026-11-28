package com.watercraft.service;

import java.util.List;

/**
 * 字典。
 *
 * <p>前端用 {@code GET /dicts/{typeCode}} 拿标签与颜色（匿名可读）；
 * 后台用剩下的增删改接口维护类型与条目。
 */
public interface DictService {

    record DictItemVo(String label, String value, Integer sort, String cssClass) {
    }

    /** 字典类型（后台列表用，带条目数） */
    record DictTypeRow(Long id, String typeCode, String typeName, String remark, long itemCount) {
    }

    /** 字典条目（后台用，带 id 以便编辑） */
    record DictItemRow(Long id, String typeCode, String label, String value, Integer sort, String cssClass) {
    }

    record DictTypeCommand(String typeCode, String typeName, String remark) {
    }

    record DictItemCommand(String label, String value, Integer sort, String cssClass) {
    }

    // ---- 前台 ----

    List<DictItemVo> listByType(String typeCode);

    // ---- 后台：类型 ----

    List<DictTypeRow> listTypes();

    Long createType(DictTypeCommand command);

    void updateType(Long id, DictTypeCommand command);

    void deleteType(Long id);

    // ---- 后台：条目 ----

    List<DictItemRow> listItems(String typeCode);

    Long createItem(String typeCode, DictItemCommand command);

    void updateItem(Long id, DictItemCommand command);

    void deleteItem(Long id);
}
