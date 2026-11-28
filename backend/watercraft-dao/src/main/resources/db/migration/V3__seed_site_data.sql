-- =============================================================================
-- watercraft · V3 站点内容种子数据
--
-- 内容：站点/作者信息（单行）、示例分类、示例标签、一篇示例文章
-- 目的：M0 阶段就能用 DBeaver 看到完整数据形态，M4 前台的列表/详情有真实数据可渲染
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. 站点信息（单行表，id 固定为 1）
-- -----------------------------------------------------------------------------
INSERT INTO site_profile (id, display_name, headline, avatar_url, bio_md, resume_md, socials)
OVERRIDING SYSTEM VALUE
VALUES (1,
        '清水',
        '一日相思十二时',
        '/me1.jpg',
        E'## 你好，我是清水\n\n这里是我的个人站点，用来存放**长文**、**词条**和**作品**。\n',
        E'## 技能\n\n- Java / Spring Boot\n- Vue 3 / TypeScript\n- PostgreSQL\n',
        '{"github": "https://github.com/", "email": "admin@watercraft.local"}'::jsonb);

SELECT setval(pg_get_serial_sequence('site_profile', 'id'), (SELECT max(id) FROM site_profile));

-- -----------------------------------------------------------------------------
-- 2. 分类与标签
-- -----------------------------------------------------------------------------
INSERT INTO blog_category (name, slug, description, sort)
VALUES ('随笔', 'essay', '想到哪写到哪', 1),
       ('技术', 'tech', '工程实践与踩坑记录', 2);

INSERT INTO blog_tag (name, slug)
VALUES ('Spring Boot', 'spring-boot'),
       ('Vue', 'vue'),
       ('PostgreSQL', 'postgresql');

-- -----------------------------------------------------------------------------
-- 3. 示例文章
-- -----------------------------------------------------------------------------
INSERT INTO blog_article (title, slug, summary, content_md, content_html, category_id, status, is_top, published_at)
VALUES ('你好，watercraft',
        'hello-watercraft',
        '重构后的第一篇文章：为什么要换掉旧的那套代码。',
        E'# 你好，watercraft\n\n这是重构之后的第一篇文章。\n\n## 为什么要重构\n\n- 旧的 `waterWiki` 是一个能跑的原型，但路由、请求层、状态管理都是临时方案\n- 超过 700 行的单文件页面已经没法维护\n- 没有后端，前端里塞了大量被注释掉的接口调用\n\n## 这一版的目标\n\n1. 前后端分离，接口契约先定\n2. 组件分层：设计系统 / 业务 / 布局 / 页面\n3. 每个模块都能独立测试\n',
        '<h1>你好，watercraft</h1><p>这是重构之后的第一篇文章。</p><h2>为什么要重构</h2><ul><li>旧的 <code>waterWiki</code> 是一个能跑的原型，但路由、请求层、状态管理都是临时方案</li><li>超过 700 行的单文件页面已经没法维护</li><li>没有后端，前端里塞了大量被注释掉的接口调用</li></ul><h2>这一版的目标</h2><ol><li>前后端分离，接口契约先定</li><li>组件分层：设计系统 / 业务 / 布局 / 页面</li><li>每个模块都能独立测试</li></ol>',
        (SELECT id FROM blog_category WHERE slug = 'essay'),
        1,
        true,
        now());

INSERT INTO blog_article_tag (article_id, tag_id)
SELECT a.id, t.id
FROM blog_article a,
     blog_tag t
WHERE a.slug = 'hello-watercraft'
  AND t.slug IN ('vue', 'postgresql');
