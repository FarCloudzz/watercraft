-- 从 forcaritas.article（MySQL）迁移过来的内容大多是他人的知乎回答，
-- 必须保留署名与出处，否则等于把别人的内容当成自己的。
-- 这两列只用于前台展示，不参与任何业务逻辑。

ALTER TABLE blog_article
    ADD COLUMN source_author VARCHAR(100),
    ADD COLUMN source_url    VARCHAR(500);

COMMENT ON COLUMN blog_article.source_author IS '原作者';
COMMENT ON COLUMN blog_article.source_url IS '原文链接';

-- 按来源过滤/去重用
CREATE INDEX idx_blog_article_source_url ON blog_article (source_url) WHERE source_url IS NOT NULL;
