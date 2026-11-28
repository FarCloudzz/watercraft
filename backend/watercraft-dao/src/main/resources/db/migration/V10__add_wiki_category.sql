-- =============================================================================
-- watercraft · V10 词条加分类
--
-- WiKi 下面分两组词条：Caritas 与 周期。它们结构完全一样，只是归类不同，
-- 所以加一个 category 字段，而不是建两张表。
--
-- 已有数据（就是那条 caritas）默认归到 caritas。
-- =============================================================================

ALTER TABLE wiki_entry
    ADD COLUMN category varchar(20) NOT NULL DEFAULT 'caritas';

COMMENT ON COLUMN wiki_entry.category IS '分类';

CREATE INDEX idx_wiki_entry_category ON wiki_entry (category);

-- 列表按「分类 + 更新时间」翻页，补一个组合索引
CREATE INDEX idx_wiki_entry_category_updated ON wiki_entry (category, updated_at DESC);
