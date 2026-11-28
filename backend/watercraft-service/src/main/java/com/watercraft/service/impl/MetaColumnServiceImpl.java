package com.watercraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.watercraft.common.exception.BizException;
import com.watercraft.common.result.ErrorCode;
import com.watercraft.dao.dto.MetaColumnRow;
import com.watercraft.dao.entity.SysTableColumn;
import com.watercraft.dao.mapper.MetaColumnMapper;
import com.watercraft.dao.mapper.SysTableColumnMapper;
import com.watercraft.service.MetaColumnService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MetaColumnServiceImpl implements MetaColumnService {

    /** 只允许查询本项目自己的表，防止探测 pg_catalog 或他人表 */
    private static final Set<String> ALLOWED_PREFIXES = Set.of("sys_", "blog_", "wiki_", "site_");
    private static final String TABLE_NAME_PATTERN = "[a-z0-9_]{1,64}";

    private final MetaColumnMapper metaColumnMapper;
    private final SysTableColumnMapper tableColumnMapper;

    public MetaColumnServiceImpl(MetaColumnMapper metaColumnMapper,
                                 SysTableColumnMapper tableColumnMapper) {
        this.metaColumnMapper = metaColumnMapper;
        this.tableColumnMapper = tableColumnMapper;
    }

    @Override
    public List<ColumnMeta> columnsOf(String table) {
        String normalized = normalize(table);

        List<MetaColumnRow> rows = metaColumnMapper.selectColumns(normalized);
        if (rows.isEmpty()) {
            throw BizException.of(ErrorCode.NOT_FOUND, "表不存在或没有可见列：" + normalized);
        }

        Map<String, SysTableColumn> overrides = tableColumnMapper
                .selectList(new LambdaQueryWrapper<SysTableColumn>()
                        .eq(SysTableColumn::getTableName, normalized))
                .stream()
                .collect(Collectors.toMap(SysTableColumn::getColumnName, Function.identity()));

        return rows.stream().map(row -> {
            SysTableColumn override = overrides.get(row.getProp());

            String label = (override != null && override.getLabel() != null)
                    ? override.getLabel()
                    : row.getLabel();

            int width = (override != null && override.getWidth() != null)
                    ? override.getWidth()
                    : estimateWidth(label);

            boolean hidden = override != null && Boolean.TRUE.equals(override.getIsHidden());
            int sort = (override != null && override.getSort() != null)
                    ? override.getSort()
                    : row.getSortOrder();

            return new ColumnMeta(row.getProp(), label, width, sort, hidden, row.getDataType());
        }).toList();
    }

    private String normalize(String table) {
        String value = table == null ? "" : table.trim().toLowerCase(Locale.ROOT);
        boolean prefixed = ALLOWED_PREFIXES.stream().anyMatch(value::startsWith);
        if (!prefixed || !value.matches(TABLE_NAME_PATTERN)) {
            throw new BizException(400, "不允许查询该表的列元数据：" + table);
        }
        return value;
    }

    /** 没有配置宽度时按字符宽度估算：中文按 18px、其余按 9px */
    private int estimateWidth(String label) {
        if (label == null || label.isBlank()) {
            return 100;
        }
        int width = 0;
        for (int i = 0; i < label.length(); i++) {
            width += label.charAt(i) > 0x2E80 ? 18 : 9;
        }
        return Math.min(Math.max(width + 40, 90), 400);
    }
}
