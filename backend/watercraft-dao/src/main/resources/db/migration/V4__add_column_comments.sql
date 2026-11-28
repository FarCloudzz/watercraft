-- =============================================================================
-- watercraft · V4 列注释：补齐缺失 + 收敛过长
--
-- 为什么单独一个迁移：
--   /api/meta/columns/{table} 直接读 pg_attribute + COMMENT 当**前端表头**，
--   所以注释必须短。V1 里有一批解释性长注释（如 access = '权限码，如 system:menu:create'），
--   在表格里会撑成 300px 的列头。
--
-- 约定（详见 docs/02 §5.1）：
--   * COMMENT 就是列头文案，2–4 个字
--   * 主键统一 'ID'，通用列统一 '创建时间' / '更新时间' / '已删除'
--   * 解释性内容写文档，不写进注释
--   * 需要长说明又想要短表头时，用 sys_table_column.label 覆盖
--
-- 本迁移把 20 张业务表的列注释统一到这个约定上。
-- =============================================================================


-- -----------------------------------------------------------------------------
-- 系统域
-- -----------------------------------------------------------------------------
COMMENT ON COLUMN sys_user.id            IS 'ID';
COMMENT ON COLUMN sys_user.username      IS '登录名';
COMMENT ON COLUMN sys_user.email         IS '邮箱';
COMMENT ON COLUMN sys_user.password_hash IS '密码哈希';
COMMENT ON COLUMN sys_user.nickname      IS '显示名';
COMMENT ON COLUMN sys_user.avatar_url    IS '头像';
COMMENT ON COLUMN sys_user.status        IS '状态';
COMMENT ON COLUMN sys_user.last_login_at IS '最后登录';
COMMENT ON COLUMN sys_user.created_at    IS '创建时间';
COMMENT ON COLUMN sys_user.updated_at    IS '更新时间';
COMMENT ON COLUMN sys_user.is_deleted    IS '已删除';

COMMENT ON COLUMN sys_role.id         IS 'ID';
COMMENT ON COLUMN sys_role.code       IS '角色编码';
COMMENT ON COLUMN sys_role.name       IS '角色名称';
COMMENT ON COLUMN sys_role.sort       IS '排序';
COMMENT ON COLUMN sys_role.status     IS '状态';
COMMENT ON COLUMN sys_role.created_at IS '创建时间';
COMMENT ON COLUMN sys_role.updated_at IS '更新时间';
COMMENT ON COLUMN sys_role.is_deleted IS '已删除';

COMMENT ON COLUMN sys_user_role.user_id IS '用户';
COMMENT ON COLUMN sys_user_role.role_id IS '角色';

COMMENT ON COLUMN sys_menu.id         IS 'ID';
COMMENT ON COLUMN sys_menu.parent_id  IS '父菜单';
COMMENT ON COLUMN sys_menu.name       IS '菜单名称';
COMMENT ON COLUMN sys_menu.com_name   IS '路由名';
COMMENT ON COLUMN sys_menu.path       IS '路由路径';
COMMENT ON COLUMN sys_menu.component  IS '组件路径';
COMMENT ON COLUMN sys_menu.icon       IS '图标';
COMMENT ON COLUMN sys_menu.type       IS '类型';
COMMENT ON COLUMN sys_menu.access     IS '权限码';
COMMENT ON COLUMN sys_menu.is_show    IS '是否显示';
COMMENT ON COLUMN sys_menu.order_num  IS '排序';
COMMENT ON COLUMN sys_menu.created_at IS '创建时间';
COMMENT ON COLUMN sys_menu.updated_at IS '更新时间';
COMMENT ON COLUMN sys_menu.is_deleted IS '已删除';

COMMENT ON COLUMN sys_role_menu.role_id IS '角色';
COMMENT ON COLUMN sys_role_menu.menu_id IS '菜单';

COMMENT ON COLUMN sys_dict_type.id         IS 'ID';
COMMENT ON COLUMN sys_dict_type.type_code  IS '类型编码';
COMMENT ON COLUMN sys_dict_type.type_name  IS '类型名称';
COMMENT ON COLUMN sys_dict_type.remark     IS '备注';
COMMENT ON COLUMN sys_dict_type.created_at IS '创建时间';
COMMENT ON COLUMN sys_dict_type.updated_at IS '更新时间';
COMMENT ON COLUMN sys_dict_type.is_deleted IS '已删除';

COMMENT ON COLUMN sys_dict_item.id         IS 'ID';
COMMENT ON COLUMN sys_dict_item.type_code  IS '字典类型';
COMMENT ON COLUMN sys_dict_item.item_label IS '标签';
COMMENT ON COLUMN sys_dict_item.item_value IS '值';
COMMENT ON COLUMN sys_dict_item.sort       IS '排序';
COMMENT ON COLUMN sys_dict_item.css_class  IS '标签颜色';
COMMENT ON COLUMN sys_dict_item.created_at IS '创建时间';
COMMENT ON COLUMN sys_dict_item.updated_at IS '更新时间';
COMMENT ON COLUMN sys_dict_item.is_deleted IS '已删除';

COMMENT ON COLUMN sys_table_column.id          IS 'ID';
COMMENT ON COLUMN sys_table_column.table_name  IS '表名';
COMMENT ON COLUMN sys_table_column.column_name IS '列名';
COMMENT ON COLUMN sys_table_column.label       IS '列头';
COMMENT ON COLUMN sys_table_column.width       IS '列宽';
COMMENT ON COLUMN sys_table_column.sort        IS '排序';
COMMENT ON COLUMN sys_table_column.is_hidden   IS '隐藏';
COMMENT ON COLUMN sys_table_column.created_at  IS '创建时间';
COMMENT ON COLUMN sys_table_column.updated_at  IS '更新时间';

COMMENT ON COLUMN sys_login_log.id         IS 'ID';
COMMENT ON COLUMN sys_login_log.user_id    IS '用户';
COMMENT ON COLUMN sys_login_log.username   IS '登录账号';
COMMENT ON COLUMN sys_login_log.ip         IS 'IP';
COMMENT ON COLUMN sys_login_log.user_agent IS 'UA';
COMMENT ON COLUMN sys_login_log.success    IS '是否成功';
COMMENT ON COLUMN sys_login_log.message    IS '结果说明';
COMMENT ON COLUMN sys_login_log.created_at IS '登录时间';

COMMENT ON COLUMN sys_oper_log.id         IS 'ID';
COMMENT ON COLUMN sys_oper_log.user_id    IS '操作用户';
COMMENT ON COLUMN sys_oper_log.username   IS '操作账号';
COMMENT ON COLUMN sys_oper_log.module     IS '模块';
COMMENT ON COLUMN sys_oper_log.action     IS '动作';
COMMENT ON COLUMN sys_oper_log.method     IS 'HTTP 方法';
COMMENT ON COLUMN sys_oper_log.uri        IS '请求路径';
COMMENT ON COLUMN sys_oper_log.params     IS '请求参数';
COMMENT ON COLUMN sys_oper_log.cost_ms    IS '耗时';
COMMENT ON COLUMN sys_oper_log.success    IS '是否成功';
COMMENT ON COLUMN sys_oper_log.ip         IS 'IP';
COMMENT ON COLUMN sys_oper_log.created_at IS '操作时间';

COMMENT ON COLUMN sys_file.id            IS 'ID';
COMMENT ON COLUMN sys_file.original_name IS '文件名';
COMMENT ON COLUMN sys_file.stored_path   IS '存储路径';
COMMENT ON COLUMN sys_file.url           IS 'URL';
COMMENT ON COLUMN sys_file.mime          IS 'MIME 类型';
COMMENT ON COLUMN sys_file.file_size     IS '大小';
COMMENT ON COLUMN sys_file.sha256        IS 'SHA256';
COMMENT ON COLUMN sys_file.uploader_id   IS '上传者';
COMMENT ON COLUMN sys_file.created_at    IS '上传时间';


-- -----------------------------------------------------------------------------
-- 博客域
-- -----------------------------------------------------------------------------
COMMENT ON COLUMN blog_category.id          IS 'ID';
COMMENT ON COLUMN blog_category.parent_id   IS '父分类';
COMMENT ON COLUMN blog_category.name        IS '分类名称';
COMMENT ON COLUMN blog_category.slug        IS 'URL 片段';
COMMENT ON COLUMN blog_category.description IS '描述';
COMMENT ON COLUMN blog_category.sort        IS '排序';
COMMENT ON COLUMN blog_category.created_at  IS '创建时间';
COMMENT ON COLUMN blog_category.updated_at  IS '更新时间';
COMMENT ON COLUMN blog_category.is_deleted  IS '已删除';

COMMENT ON COLUMN blog_tag.id         IS 'ID';
COMMENT ON COLUMN blog_tag.name       IS '标签名';
COMMENT ON COLUMN blog_tag.slug       IS 'URL 片段';
COMMENT ON COLUMN blog_tag.created_at IS '创建时间';

COMMENT ON COLUMN blog_article.id           IS 'ID';
COMMENT ON COLUMN blog_article.title        IS '标题';
COMMENT ON COLUMN blog_article.slug         IS 'URL 片段';
COMMENT ON COLUMN blog_article.summary      IS '摘要';
COMMENT ON COLUMN blog_article.cover_url    IS '封面';
COMMENT ON COLUMN blog_article.content_md   IS '正文';
COMMENT ON COLUMN blog_article.content_html IS 'HTML';
COMMENT ON COLUMN blog_article.category_id  IS '分类';
COMMENT ON COLUMN blog_article.status       IS '状态';
COMMENT ON COLUMN blog_article.is_top       IS '置顶';
COMMENT ON COLUMN blog_article.view_count   IS '阅读量';
COMMENT ON COLUMN blog_article.published_at IS '发布时间';
COMMENT ON COLUMN blog_article.created_at   IS '创建时间';
COMMENT ON COLUMN blog_article.updated_at   IS '更新时间';
COMMENT ON COLUMN blog_article.is_deleted   IS '已删除';
COMMENT ON COLUMN blog_article.version      IS '版本';

COMMENT ON COLUMN blog_article_tag.article_id IS '文章';
COMMENT ON COLUMN blog_article_tag.tag_id     IS '标签';


-- -----------------------------------------------------------------------------
-- 知识库域
-- -----------------------------------------------------------------------------
COMMENT ON COLUMN wiki_entry.id           IS 'ID';
COMMENT ON COLUMN wiki_entry.keyword      IS '关键词';
COMMENT ON COLUMN wiki_entry.title        IS '标题';
COMMENT ON COLUMN wiki_entry.content_md   IS '正文';
COMMENT ON COLUMN wiki_entry.content_html IS 'HTML';
COMMENT ON COLUMN wiki_entry.author_id    IS '作者';
COMMENT ON COLUMN wiki_entry.status       IS '状态';
COMMENT ON COLUMN wiki_entry.version      IS '版本';
COMMENT ON COLUMN wiki_entry.created_at   IS '创建时间';
COMMENT ON COLUMN wiki_entry.updated_at   IS '更新时间';
COMMENT ON COLUMN wiki_entry.is_deleted   IS '已删除';

COMMENT ON COLUMN wiki_entry_revision.id           IS 'ID';
COMMENT ON COLUMN wiki_entry_revision.entry_id     IS '词条';
COMMENT ON COLUMN wiki_entry_revision.version      IS '版本';
COMMENT ON COLUMN wiki_entry_revision.content_md   IS '版本正文';
COMMENT ON COLUMN wiki_entry_revision.content_html IS 'HTML';
COMMENT ON COLUMN wiki_entry_revision.editor_id    IS '编辑者';
COMMENT ON COLUMN wiki_entry_revision.remark       IS '备注';
COMMENT ON COLUMN wiki_entry_revision.created_at   IS '保存时间';


-- -----------------------------------------------------------------------------
-- 站点内容域
-- -----------------------------------------------------------------------------
COMMENT ON COLUMN site_profile.id           IS 'ID';
COMMENT ON COLUMN site_profile.display_name IS '显示名';
COMMENT ON COLUMN site_profile.headline     IS '签名';
COMMENT ON COLUMN site_profile.avatar_url   IS '头像';
COMMENT ON COLUMN site_profile.bio_md       IS '关于我';
COMMENT ON COLUMN site_profile.resume_md    IS '简历';
COMMENT ON COLUMN site_profile.socials      IS '社交链接';
COMMENT ON COLUMN site_profile.updated_at   IS '更新时间';

COMMENT ON COLUMN life_moment.id         IS 'ID';
COMMENT ON COLUMN life_moment.title      IS '标题';
COMMENT ON COLUMN life_moment.content_md IS '正文';
COMMENT ON COLUMN life_moment.images     IS '图片';
COMMENT ON COLUMN life_moment.mood       IS '心情';
COMMENT ON COLUMN life_moment.location   IS '地点';
COMMENT ON COLUMN life_moment.taken_at   IS '发生时间';
COMMENT ON COLUMN life_moment.created_at IS '创建时间';
COMMENT ON COLUMN life_moment.updated_at IS '更新时间';
COMMENT ON COLUMN life_moment.is_deleted IS '已删除';

COMMENT ON COLUMN work_item.id         IS 'ID';
COMMENT ON COLUMN work_item.title      IS '标题';
COMMENT ON COLUMN work_item.summary    IS '简介';
COMMENT ON COLUMN work_item.cover_url  IS '封面';
COMMENT ON COLUMN work_item.content_md IS '正文';
COMMENT ON COLUMN work_item.tech       IS '技术栈';
COMMENT ON COLUMN work_item.repo_url   IS '仓库地址';
COMMENT ON COLUMN work_item.demo_url   IS '演示地址';
COMMENT ON COLUMN work_item.sort       IS '排序';
COMMENT ON COLUMN work_item.status     IS '状态';
COMMENT ON COLUMN work_item.created_at IS '创建时间';
COMMENT ON COLUMN work_item.updated_at IS '更新时间';
COMMENT ON COLUMN work_item.is_deleted IS '已删除';
