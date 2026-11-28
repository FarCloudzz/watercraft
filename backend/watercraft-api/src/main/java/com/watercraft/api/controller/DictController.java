package com.watercraft.api.controller;

import com.watercraft.common.result.Result;
import com.watercraft.service.DictService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 字典接口。
 *
 * <p>{@code GET /dicts/{typeCode}} 是给前台用的标签表，匿名可读；
 * 其余是后台维护接口，需要 {@code system:dict:*}。
 */
@RestController
@RequestMapping("/dicts")
public class DictController {

    private final DictService dictService;

    public DictController(DictService dictService) {
        this.dictService = dictService;
    }

    /** 前台：按类型取标签 */
    @GetMapping("/{typeCode}")
    public Result<List<DictService.DictItemVo>> listByType(@PathVariable String typeCode) {
        return Result.ok(dictService.listByType(typeCode));
    }

    // ---------------------------------------------------------------- 后台：类型

    @GetMapping("/types")
    @PreAuthorize("hasAuthority('system:dict:list')")
    public Result<List<DictService.DictTypeRow>> listTypes() {
        return Result.ok(dictService.listTypes());
    }

    @PostMapping("/types")
    @PreAuthorize("hasAuthority('system:dict:create')")
    public Result<Long> createType(@RequestBody DictService.DictTypeCommand command) {
        return Result.ok(dictService.createType(command));
    }

    @PutMapping("/types/{id}")
    @PreAuthorize("hasAuthority('system:dict:update')")
    public Result<Void> updateType(@PathVariable Long id, @RequestBody DictService.DictTypeCommand command) {
        dictService.updateType(id, command);
        return Result.ok();
    }

    @DeleteMapping("/types/{id}")
    @PreAuthorize("hasAuthority('system:dict:delete')")
    public Result<Void> deleteType(@PathVariable Long id) {
        dictService.deleteType(id);
        return Result.ok();
    }

    // ---------------------------------------------------------------- 后台：条目

    @GetMapping("/{typeCode}/items")
    @PreAuthorize("hasAuthority('system:dict:list')")
    public Result<List<DictService.DictItemRow>> listItems(@PathVariable String typeCode) {
        return Result.ok(dictService.listItems(typeCode));
    }

    @PostMapping("/{typeCode}/items")
    @PreAuthorize("hasAuthority('system:dict:create')")
    public Result<Long> createItem(@PathVariable String typeCode,
                                   @RequestBody DictService.DictItemCommand command) {
        return Result.ok(dictService.createItem(typeCode, command));
    }

    @PutMapping("/items/{id}")
    @PreAuthorize("hasAuthority('system:dict:update')")
    public Result<Void> updateItem(@PathVariable Long id, @RequestBody DictService.DictItemCommand command) {
        dictService.updateItem(id, command);
        return Result.ok();
    }

    @DeleteMapping("/items/{id}")
    @PreAuthorize("hasAuthority('system:dict:delete')")
    public Result<Void> deleteItem(@PathVariable Long id) {
        dictService.deleteItem(id);
        return Result.ok();
    }
}
