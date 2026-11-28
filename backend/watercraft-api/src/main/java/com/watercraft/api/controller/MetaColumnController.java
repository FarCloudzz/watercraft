package com.watercraft.api.controller;

import com.watercraft.common.result.Result;
import com.watercraft.service.MetaColumnService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 列元数据：{@code GET /meta/columns/{table}}。
 *
 * <p>表名白名单在 service 层校验，只允许 {@code sys_ / blog_ / wiki_ / site_} 前缀。
 */
@RestController
@RequestMapping("/meta/columns")
public class MetaColumnController {

    private final MetaColumnService metaColumnService;

    public MetaColumnController(MetaColumnService metaColumnService) {
        this.metaColumnService = metaColumnService;
    }

    @GetMapping("/{table}")
    public Result<List<MetaColumnService.ColumnMeta>> columns(@PathVariable String table) {
        return Result.ok(metaColumnService.columnsOf(table));
    }
}
