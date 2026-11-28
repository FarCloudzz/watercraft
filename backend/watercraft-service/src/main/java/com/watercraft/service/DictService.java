package com.watercraft.service;

import java.util.List;

/** 字典。前端用 {@code GET /dicts/{typeCode}} 拿标签与颜色。 */
public interface DictService {

    record DictItemVo(String label, String value, Integer sort, String cssClass) {
    }

    List<DictItemVo> listByType(String typeCode);
}
