-- =============================================================================
-- watercraft · V1 初始化表结构
--
-- 全局约定：
--   * 不使用物理外键 —— 关联完整性由 Service 层保证，关联列建普通索引
--   * 软删除     is_deleted SMALLINT NOT NULL DEFAULT 0（0 正常 / 1 已删）
--   * 乐观锁     version INTEGER NOT NULL DEFAULT 0
--   * 时间       TIMESTAMPTZ，默认 now()
--   * 注释       每张表、每个语义列都写 COMMENT —— 它是 /api/meta/columns 的数据来源
--   * 主键       BIGINT GENERATED ALWAYS AS IDENTITY
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pg_trgm;   -- 模糊检索；PG13+ 为 trusted extension
CREATE EXTENSION IF NOT EXISTS pgcrypto;  -- 种子数据用 crypt() 生成 BCrypt 密码

-- -----------------------------------------------------------------------------
-- 通用函数：UPDATE 时自动刷新 updated_at
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION trg_set_updated_at()
    RETURNS TRIGGER AS
$$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

COMMENT ON FUNCTION trg_set_updated_at() IS 'UPDATE 前自动把 updated_at 设为 now()';


-- =============================================================================
-- 一、系统域 sys_
-- =============================================================================

CREATE TABLE sys_user
(
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username      VARCHAR(64)  NOT NULL,
    email         VARCHAR(128) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    nickname      VARCHAR(64),
    avatar_url    VARCHAR(500),
    status        SMALLINT     NOT NULL DEFAULT 1,
    last_login_at TIMESTAMPTZ,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    is_deleted    SMALLINT     NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX uk_sys_user_username ON sys_user (lower(username)) WHERE is_deleted = 0;
CREATE UNIQUE INDEX uk_sys_user_email ON sys_user (lower(email)) WHERE is_deleted = 0;

COMMENT ON TABLE sys_user IS '用户';
COMMENT ON COLUMN sys_user.username IS '登录名';
COMMENT ON COLUMN sys_user.email IS '邮箱（登录账号）';
COMMENT ON COLUMN sys_user.password_hash IS 'BCrypt 密码哈希';
COMMENT ON COLUMN sys_user.nickname IS '显示名';
COMMENT ON COLUMN sys_user.avatar_url IS '头像地址';
COMMENT ON COLUMN sys_user.status IS '状态：1 正常 0 禁用';
COMMENT ON COLUMN sys_user.last_login_at IS '最后登录时间';
COMMENT ON COLUMN sys_user.is_deleted IS '软删除：0 正常 1 已删';

CREATE TABLE sys_role
(
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code       VARCHAR(64) NOT NULL,
    name       VARCHAR(64) NOT NULL,
    sort       INTEGER     NOT NULL DEFAULT 0,
    status     SMALLINT    NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted SMALLINT    NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX uk_sys_role_code ON sys_role (code) WHERE is_deleted = 0;

COMMENT ON TABLE sys_role IS '角色';
COMMENT ON COLUMN sys_role.code IS '角色编码，如 admin / reader';
COMMENT ON COLUMN sys_role.name IS '角色名称';
COMMENT ON COLUMN sys_role.sort IS '排序';
COMMENT ON COLUMN sys_role.status IS '状态：1 正常 0 停用';

CREATE TABLE sys_user_role
(
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id)
);

CREATE INDEX idx_sys_user_role_role ON sys_user_role (role_id);

COMMENT ON TABLE sys_user_role IS '用户-角色关联';
COMMENT ON COLUMN sys_user_role.user_id IS '用户 ID（sys_user.id）';
COMMENT ON COLUMN sys_user_role.role_id IS '角色 ID（sys_role.id）';

CREATE TABLE sys_menu
(
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    parent_id  BIGINT       NOT NULL DEFAULT 0,
    name       VARCHAR(64)  NOT NULL,
    com_name   VARCHAR(64),
    path       VARCHAR(255) NOT NULL DEFAULT '',
    component  VARCHAR(255),
    icon       VARCHAR(64),
    type       SMALLINT     NOT NULL DEFAULT 1,
    access     VARCHAR(128),
    is_show    SMALLINT     NOT NULL DEFAULT 1,
    order_num  INTEGER      NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    is_deleted SMALLINT     NOT NULL DEFAULT 0
);

CREATE INDEX idx_sys_menu_parent ON sys_menu (parent_id) WHERE is_deleted = 0;
CREATE INDEX idx_sys_menu_order ON sys_menu (order_num) WHERE is_deleted = 0;

COMMENT ON TABLE sys_menu IS '菜单与权限点';
COMMENT ON COLUMN sys_menu.parent_id IS '父菜单 ID，0 表示根';
COMMENT ON COLUMN sys_menu.name IS '菜单名称';
COMMENT ON COLUMN sys_menu.com_name IS '路由名称（前端 route.name）';
COMMENT ON COLUMN sys_menu.path IS '路由路径';
COMMENT ON COLUMN sys_menu.component IS '前端组件相对路径';
COMMENT ON COLUMN sys_menu.icon IS '图标名';
COMMENT ON COLUMN sys_menu.type IS '类型：0 目录 1 菜单 2 按钮';
COMMENT ON COLUMN sys_menu.access IS '权限码，如 system:menu:create';
COMMENT ON COLUMN sys_menu.is_show IS '是否显示：1 显示 0 隐藏';
COMMENT ON COLUMN sys_menu.order_num IS '同级排序';

CREATE TABLE sys_role_menu
(
    role_id BIGINT NOT NULL,
    menu_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, menu_id)
);

CREATE INDEX idx_sys_role_menu_menu ON sys_role_menu (menu_id);

COMMENT ON TABLE sys_role_menu IS '角色-菜单关联';
COMMENT ON COLUMN sys_role_menu.role_id IS '角色 ID（sys_role.id）';
COMMENT ON COLUMN sys_role_menu.menu_id IS '菜单 ID（sys_menu.id）';

CREATE TABLE sys_dict_type
(
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    type_code  VARCHAR(64) NOT NULL,
    type_name  VARCHAR(64) NOT NULL,
    remark     VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted SMALLINT    NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX uk_sys_dict_type_code ON sys_dict_type (type_code) WHERE is_deleted = 0;

COMMENT ON TABLE sys_dict_type IS '字典类型';
COMMENT ON COLUMN sys_dict_type.type_code IS '类型编码，如 articleStatus';
COMMENT ON COLUMN sys_dict_type.type_name IS '类型名称';

CREATE TABLE sys_dict_item
(
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    type_code  VARCHAR(64)  NOT NULL,
    item_label VARCHAR(64)  NOT NULL,
    item_value VARCHAR(64)  NOT NULL,
    sort       INTEGER      NOT NULL DEFAULT 0,
    css_class  VARCHAR(32),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    is_deleted SMALLINT     NOT NULL DEFAULT 0
);

CREATE INDEX idx_sys_dict_item_type ON sys_dict_item (type_code) WHERE is_deleted = 0;

COMMENT ON TABLE sys_dict_item IS '字典项';
COMMENT ON COLUMN sys_dict_item.type_code IS '所属类型编码（sys_dict_type.type_code）';
COMMENT ON COLUMN sys_dict_item.item_label IS '显示文本';
COMMENT ON COLUMN sys_dict_item.item_value IS '实际值';
COMMENT ON COLUMN sys_dict_item.sort IS '排序';
COMMENT ON COLUMN sys_dict_item.css_class IS '前端标签颜色：primary/success/warning/danger/info';

CREATE TABLE sys_table_column
(
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    table_name  VARCHAR(64)  NOT NULL,
    column_name VARCHAR(64)  NOT NULL,
    label       VARCHAR(64),
    width       INTEGER,
    sort        INTEGER,
    is_hidden   BOOLEAN      NOT NULL DEFAULT false,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uk_sys_table_column ON sys_table_column (table_name, column_name);

COMMENT ON TABLE sys_table_column IS '列元数据人工覆盖（宽度 / 隐藏 / 标签），未配置时回落到 pg_attribute + COMMENT';
COMMENT ON COLUMN sys_table_column.table_name IS '表名';
COMMENT ON COLUMN sys_table_column.column_name IS '列名';
COMMENT ON COLUMN sys_table_column.label IS '覆盖的显示标签';
COMMENT ON COLUMN sys_table_column.width IS '覆盖的列宽（px）';
COMMENT ON COLUMN sys_table_column.sort IS '覆盖的排序';
COMMENT ON COLUMN sys_table_column.is_hidden IS '是否在表格中隐藏';

CREATE TABLE sys_login_log
(
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT,
    username   VARCHAR(64),
    ip         VARCHAR(64),
    user_agent VARCHAR(500),
    success    BOOLEAN     NOT NULL DEFAULT true,
    message    VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_sys_login_log_time ON sys_login_log (created_at DESC);
CREATE INDEX idx_sys_login_log_user ON sys_login_log (user_id);

COMMENT ON TABLE sys_login_log IS '登录日志';
COMMENT ON COLUMN sys_login_log.success IS '是否成功';

CREATE TABLE sys_oper_log
(
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT,
    username   VARCHAR(64),
    module     VARCHAR(64),
    action     VARCHAR(64),
    method     VARCHAR(16),
    uri        VARCHAR(255),
    params     TEXT,
    cost_ms    INTEGER,
    success    BOOLEAN     NOT NULL DEFAULT true,
    ip         VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_sys_oper_log_time ON sys_oper_log (created_at DESC);

COMMENT ON TABLE sys_oper_log IS '操作日志';
COMMENT ON COLUMN sys_oper_log.module IS '业务模块';
COMMENT ON COLUMN sys_oper_log.action IS '动作描述';
COMMENT ON COLUMN sys_oper_log.params IS '请求参数（已脱敏、截断）';
COMMENT ON COLUMN sys_oper_log.cost_ms IS '耗时（毫秒）';

CREATE TABLE sys_file
(
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    original_name VARCHAR(255) NOT NULL,
    stored_path   VARCHAR(500) NOT NULL,
    url           VARCHAR(500) NOT NULL,
    mime          VARCHAR(128),
    file_size     BIGINT       NOT NULL DEFAULT 0,
    sha256        VARCHAR(64),
    uploader_id   BIGINT,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_sys_file_uploader ON sys_file (uploader_id);
CREATE INDEX idx_sys_file_sha256 ON sys_file (sha256);

COMMENT ON TABLE sys_file IS '上传文件';
COMMENT ON COLUMN sys_file.stored_path IS '相对磁盘路径';
COMMENT ON COLUMN sys_file.url IS '对外访问 URL';
COMMENT ON COLUMN sys_file.sha256 IS '内容哈希，用于去重';


-- =============================================================================
-- 二、博客域 blog_
-- =============================================================================

CREATE TABLE blog_category
(
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    parent_id   BIGINT       NOT NULL DEFAULT 0,
    name        VARCHAR(64)  NOT NULL,
    slug        VARCHAR(64)  NOT NULL,
    description VARCHAR(255),
    sort        INTEGER      NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    is_deleted  SMALLINT     NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX uk_blog_category_slug ON blog_category (slug) WHERE is_deleted = 0;
CREATE INDEX idx_blog_category_parent ON blog_category (parent_id) WHERE is_deleted = 0;

COMMENT ON TABLE blog_category IS '博客分类';
COMMENT ON COLUMN blog_category.parent_id IS '父分类 ID，0 表示根';
COMMENT ON COLUMN blog_category.slug IS 'URL 片段（唯一）';
COMMENT ON COLUMN blog_category.description IS '分类描述';
COMMENT ON COLUMN blog_category.sort IS '排序';

CREATE TABLE blog_tag
(
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(64) NOT NULL,
    slug       VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uk_blog_tag_slug ON blog_tag (slug);

COMMENT ON TABLE blog_tag IS '博客标签';
COMMENT ON COLUMN blog_tag.name IS '标签名';
COMMENT ON COLUMN blog_tag.slug IS 'URL 片段（唯一）';

CREATE TABLE blog_article
(
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title        VARCHAR(200) NOT NULL,
    slug         VARCHAR(200) NOT NULL,
    summary      VARCHAR(500),
    cover_url    VARCHAR(500),
    content_md   TEXT         NOT NULL DEFAULT '',
    content_html TEXT         NOT NULL DEFAULT '',
    category_id  BIGINT,
    status       SMALLINT     NOT NULL DEFAULT 0,
    is_top       BOOLEAN      NOT NULL DEFAULT false,
    view_count   BIGINT       NOT NULL DEFAULT 0,
    published_at TIMESTAMPTZ,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    is_deleted   SMALLINT     NOT NULL DEFAULT 0,
    version      INTEGER      NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX uk_blog_article_slug ON blog_article (slug) WHERE is_deleted = 0;
CREATE INDEX idx_blog_article_pub ON blog_article (status, published_at DESC) WHERE is_deleted = 0;
CREATE INDEX idx_blog_article_category ON blog_article (category_id);
CREATE INDEX idx_blog_article_title_trgm ON blog_article USING gin (title gin_trgm_ops);
CREATE INDEX idx_blog_article_summary_trgm ON blog_article USING gin (summary gin_trgm_ops);

COMMENT ON TABLE blog_article IS '博客文章';
COMMENT ON COLUMN blog_article.title IS '标题';
COMMENT ON COLUMN blog_article.slug IS 'URL 片段（软删范围内唯一）';
COMMENT ON COLUMN blog_article.summary IS '摘要';
COMMENT ON COLUMN blog_article.cover_url IS '封面图地址';
COMMENT ON COLUMN blog_article.content_md IS 'Markdown 原文（编辑器写入）';
COMMENT ON COLUMN blog_article.content_html IS '服务端渲染后的 HTML（读接口直接返回）';
COMMENT ON COLUMN blog_article.category_id IS '分类 ID（blog_category.id，无物理外键）';
COMMENT ON COLUMN blog_article.status IS '状态：0 草稿 1 已发布 2 已归档';
COMMENT ON COLUMN blog_article.is_top IS '是否置顶';
COMMENT ON COLUMN blog_article.view_count IS '阅读量';
COMMENT ON COLUMN blog_article.published_at IS '发布时间';
COMMENT ON COLUMN blog_article.version IS '乐观锁版本号';

CREATE TABLE blog_article_tag
(
    article_id BIGINT NOT NULL,
    tag_id     BIGINT NOT NULL,
    PRIMARY KEY (article_id, tag_id)
);

CREATE INDEX idx_blog_article_tag_tag ON blog_article_tag (tag_id);

COMMENT ON TABLE blog_article_tag IS '文章-标签关联';
COMMENT ON COLUMN blog_article_tag.article_id IS '文章 ID（blog_article.id）';
COMMENT ON COLUMN blog_article_tag.tag_id IS '标签 ID（blog_tag.id）';


-- =============================================================================
-- 三、知识库域 wiki_
-- =============================================================================

CREATE TABLE wiki_entry
(
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    keyword      VARCHAR(100) NOT NULL,
    title        VARCHAR(200) NOT NULL,
    content_md   TEXT         NOT NULL DEFAULT '',
    content_html TEXT         NOT NULL DEFAULT '',
    author_id    BIGINT,
    status       SMALLINT     NOT NULL DEFAULT 1,
    version      INTEGER      NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    is_deleted   SMALLINT     NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX uk_wiki_entry_keyword ON wiki_entry (lower(keyword)) WHERE is_deleted = 0;
CREATE INDEX idx_wiki_entry_author ON wiki_entry (author_id);
CREATE INDEX idx_wiki_entry_keyword_trgm ON wiki_entry USING gin (keyword gin_trgm_ops);
CREATE INDEX idx_wiki_entry_title_trgm ON wiki_entry USING gin (title gin_trgm_ops);

COMMENT ON TABLE wiki_entry IS 'Wiki 词条';
COMMENT ON COLUMN wiki_entry.keyword IS '关键词（忽略大小写唯一）';
COMMENT ON COLUMN wiki_entry.title IS '词条标题';
COMMENT ON COLUMN wiki_entry.content_md IS 'Markdown 原文';
COMMENT ON COLUMN wiki_entry.content_html IS '渲染后的 HTML';
COMMENT ON COLUMN wiki_entry.author_id IS '作者 ID（sys_user.id，无物理外键）';
COMMENT ON COLUMN wiki_entry.status IS '状态：1 正常 0 下架';
COMMENT ON COLUMN wiki_entry.version IS '乐观锁版本号，自动保存冲突检测';

CREATE TABLE wiki_entry_revision
(
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    entry_id     BIGINT      NOT NULL,
    version      INTEGER     NOT NULL,
    content_md   TEXT        NOT NULL DEFAULT '',
    content_html TEXT        NOT NULL DEFAULT '',
    editor_id    BIGINT,
    remark       VARCHAR(255),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uk_wiki_revision ON wiki_entry_revision (entry_id, version);
CREATE INDEX idx_wiki_revision_entry ON wiki_entry_revision (entry_id, created_at DESC);

COMMENT ON TABLE wiki_entry_revision IS 'Wiki 词条历史版本';
COMMENT ON COLUMN wiki_entry_revision.entry_id IS '词条 ID（wiki_entry.id）';
COMMENT ON COLUMN wiki_entry_revision.version IS '对应词条版本号';
COMMENT ON COLUMN wiki_entry_revision.editor_id IS '编辑者 ID';
COMMENT ON COLUMN wiki_entry_revision.remark IS '版本备注';


-- =============================================================================
-- 四、站点内容域 site_
-- =============================================================================

CREATE TABLE site_profile
(
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    display_name VARCHAR(64)  NOT NULL DEFAULT '清水',
    headline     VARCHAR(200),
    avatar_url   VARCHAR(500),
    bio_md       TEXT         NOT NULL DEFAULT '',
    resume_md    TEXT         NOT NULL DEFAULT '',
    socials      JSONB        NOT NULL DEFAULT '{}'::jsonb,
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_site_profile_singleton CHECK (id = 1)
);

COMMENT ON TABLE site_profile IS '站点/作者信息（单行表，仅 id = 1）';
COMMENT ON COLUMN site_profile.display_name IS '显示名';
COMMENT ON COLUMN site_profile.headline IS '一句话签名';
COMMENT ON COLUMN site_profile.avatar_url IS '头像地址';
COMMENT ON COLUMN site_profile.bio_md IS '关于我（Markdown）';
COMMENT ON COLUMN site_profile.resume_md IS '简历（Markdown）';
COMMENT ON COLUMN site_profile.socials IS '社交链接 { "github": "..." }';

CREATE TABLE life_moment
(
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title      VARCHAR(200),
    content_md TEXT        NOT NULL DEFAULT '',
    images     JSONB       NOT NULL DEFAULT '[]'::jsonb,
    mood       VARCHAR(32),
    location   VARCHAR(128),
    taken_at   TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted SMALLINT    NOT NULL DEFAULT 0
);

CREATE INDEX idx_life_moment_taken ON life_moment (taken_at DESC NULLS LAST) WHERE is_deleted = 0;

COMMENT ON TABLE life_moment IS '生活记录';
COMMENT ON COLUMN life_moment.title IS '标题';
COMMENT ON COLUMN life_moment.content_md IS '正文（Markdown）';
COMMENT ON COLUMN life_moment.images IS '图片数组：[{ "url": "...", "caption": "..." }]';
COMMENT ON COLUMN life_moment.mood IS '心情标签';
COMMENT ON COLUMN life_moment.location IS '地点';
COMMENT ON COLUMN life_moment.taken_at IS '发生时间';

CREATE TABLE work_item
(
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title      VARCHAR(200) NOT NULL,
    summary    VARCHAR(500),
    cover_url  VARCHAR(500),
    content_md TEXT         NOT NULL DEFAULT '',
    tech       JSONB        NOT NULL DEFAULT '[]'::jsonb,
    repo_url   VARCHAR(500),
    demo_url   VARCHAR(500),
    sort       INTEGER      NOT NULL DEFAULT 0,
    status     SMALLINT     NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    is_deleted SMALLINT     NOT NULL DEFAULT 0
);

CREATE INDEX idx_work_item_sort ON work_item (sort) WHERE is_deleted = 0;

COMMENT ON TABLE work_item IS '作品';
COMMENT ON COLUMN work_item.summary IS '一句话简介';
COMMENT ON COLUMN work_item.cover_url IS '封面图';
COMMENT ON COLUMN work_item.content_md IS '详情（Markdown）';
COMMENT ON COLUMN work_item.tech IS '技术栈数组：["Vue","Spring Boot"]';
COMMENT ON COLUMN work_item.repo_url IS '仓库地址';
COMMENT ON COLUMN work_item.demo_url IS '演示地址';
COMMENT ON COLUMN work_item.status IS '状态：1 展示 0 隐藏';


-- =============================================================================
-- 五、updated_at 自动维护触发器
--   应用层即使不写 updated_at，数据库也会保证正确；用 DBeaver 手改数据同样生效。
-- =============================================================================

CREATE TRIGGER set_updated_at BEFORE UPDATE ON sys_user         FOR EACH ROW EXECUTE FUNCTION trg_set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON sys_role         FOR EACH ROW EXECUTE FUNCTION trg_set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON sys_menu         FOR EACH ROW EXECUTE FUNCTION trg_set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON sys_dict_type    FOR EACH ROW EXECUTE FUNCTION trg_set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON sys_dict_item    FOR EACH ROW EXECUTE FUNCTION trg_set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON sys_table_column FOR EACH ROW EXECUTE FUNCTION trg_set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON blog_category    FOR EACH ROW EXECUTE FUNCTION trg_set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON blog_article     FOR EACH ROW EXECUTE FUNCTION trg_set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON wiki_entry       FOR EACH ROW EXECUTE FUNCTION trg_set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON site_profile     FOR EACH ROW EXECUTE FUNCTION trg_set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON life_moment      FOR EACH ROW EXECUTE FUNCTION trg_set_updated_at();
CREATE TRIGGER set_updated_at BEFORE UPDATE ON work_item        FOR EACH ROW EXECUTE FUNCTION trg_set_updated_at();
