package com.watercraft.api.controller;

import com.watercraft.common.result.Result;
import com.watercraft.service.DictService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 字典：{@code GET /dicts/{typeCode}}，替代旧项目的 {@code /dict/getDictVoList/{type}}。 */
@RestController
@RequestMapping("/dicts")
public class DictController {

    private final DictService dictService;

    public DictController(DictService dictService) {
        this.dictService = dictService;
    }

    @GetMapping("/{typeCode}")
    public Result<List<DictService.DictItemVo>> list(@PathVariable String typeCode) {
        return Result.ok(dictService.listByType(typeCode));
    }
}
