-- =============================================================================
-- watercraft · V11 文章历史版本
--
-- 词条有历史（wiki_entry_revision），文章没有。这里补一张对称的表。
--
-- 和词条那张的区别：**连标题和摘要一起存**。
-- 文章改标题比词条常见，只存正文的话「改标题」这件事在历史里看不出来。
--
-- version 与 blog_article.version 对应：每保存一次 +1，同一篇文章内唯一。
-- =============================================================================

CREATE TABLE blog_article_revision
(
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    article_id   bigint                      NOT NULL,
    version      integer                     NOT NULL,
    title        varchar(200)                NOT NULL,
    summary      varchar(500),
    content_md   text                        NOT NULL DEFAULT '',
    content_html text                        NOT NULL DEFAULT '',
    editor_id    bigint,
    remark       varchar(255),
    created_at   timestamptz                 NOT NULL DEFAULT now()
);

COMMENT ON TABLE blog_article_revision IS '文章历史';

COMMENT ON COLUMN blog_article_revision.id IS 'ID';
COMMENT ON COLUMN blog_article_revision.article_id IS '文章ID';
COMMENT ON COLUMN blog_article_revision.version IS '版本';
COMMENT ON COLUMN blog_article_revision.title IS '标题';
COMMENT ON COLUMN blog_article_revision.summary IS '摘要';
COMMENT ON COLUMN blog_article_revision.content_md IS '正文';
COMMENT ON COLUMN blog_article_revision.content_html IS 'HTML';
COMMENT ON COLUMN blog_article_revision.editor_id IS '编辑者';
COMMENT ON COLUMN blog_article_revision.remark IS '备注';
COMMENT ON COLUMN blog_article_revision.created_at IS '创建时间';

-- 同一篇文章内版本号不重复
CREATE UNIQUE INDEX uk_article_revision ON blog_article_revision (article_id, version);
CREATE INDEX idx_article_revision_article ON blog_article_revision (article_id, version DESC);
