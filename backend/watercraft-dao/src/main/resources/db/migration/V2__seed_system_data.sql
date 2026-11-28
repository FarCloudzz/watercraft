-- =============================================================================
-- watercraft · V2 系统域种子数据
--
-- 内容：角色、管理员账号、菜单树、角色菜单授权、字典
-- 说明：菜单显式指定 id（OVERRIDING SYSTEM VALUE），便于子节点的 parent_id 引用，
--       末尾用 setval 把 identity 序列校正到 max(id)，后续自增不会撞号。
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. 角色
-- -----------------------------------------------------------------------------
INSERT INTO sys_role (code, name, sort, status)
VALUES ('admin', '超级管理员', 1, 1),
       ('reader', '只读访客', 2, 1);

-- -----------------------------------------------------------------------------
-- 2. 管理员账号
--    crypt(... gen_salt('bf', 10)) 生成 BCrypt 哈希，Spring Security 的
--    BCryptPasswordEncoder 可直接校验。初始密码 123456，登录后请尽快修改。
-- -----------------------------------------------------------------------------
INSERT INTO sys_user (username, email, password_hash, nickname, status)
VALUES ('admin',
        'admin@watercraft.local',
        crypt('123456', gen_salt('bf', 10)),
        '清水',
        1);

INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id
FROM sys_user u,
     sys_role r
WHERE u.username = 'admin'
  AND r.code = 'admin';

-- -----------------------------------------------------------------------------
-- 3. 菜单树
--    type: 0 目录 / 1 菜单 / 2 按钮
--    component 为前端组件相对路径，由前端拼成 () => import('@/views/{component}.vue')
--    access 为权限码，同时用于后端 @PreAuthorize 与前端 v-perm
-- -----------------------------------------------------------------------------
INSERT INTO sys_menu (id, parent_id, name, com_name, path, component, icon, type, access, is_show, order_num)
OVERRIDING SYSTEM VALUE
VALUES
    -- 一级目录
    (1, 0, '系统管理', 'system', '/system', NULL, 'Setting', 0, NULL, 1, 10),
    (2, 0, '内容管理', 'content', '/content', NULL, 'Document', 0, NULL, 1, 20),
    (3, 0, '站点设置', 'site', '/site', NULL, 'Avatar', 0, NULL, 1, 30),

    -- 系统管理
    (11, 1, '菜单管理', 'systemMenu', '/system/menu', 'admin/system/menu/index', 'Menu', 1, 'system:menu:list', 1, 1),
    (12, 1, '用户管理', 'systemUser', '/system/user', 'admin/system/user/index', 'User', 1, 'system:user:list', 1, 2),
    (13, 1, '角色管理', 'systemRole', '/system/role', 'admin/system/role/index', 'Key', 1, 'system:role:list', 1, 3),
    (14, 1, '字典管理', 'systemDict', '/system/dict', 'admin/system/dict/index', 'Notebook', 1, 'system:dict:list', 1, 4),
    (15, 1, '日志管理', 'systemLog', '/system/log', 'admin/system/log/index', 'Tickets', 1, 'system:log:list', 1, 5),

    -- 菜单管理的按钮权限
    (111, 11, '新增', NULL, '', NULL, NULL, 2, 'system:menu:create', 1, 1),
    (112, 11, '修改', NULL, '', NULL, NULL, 2, 'system:menu:update', 1, 2),
    (113, 11, '删除', NULL, '', NULL, NULL, 2, 'system:menu:delete', 1, 3),

    -- 用户管理的按钮权限
    (121, 12, '新增', NULL, '', NULL, NULL, 2, 'system:user:create', 1, 1),
    (122, 12, '修改', NULL, '', NULL, NULL, 2, 'system:user:update', 1, 2),
    (123, 12, '删除', NULL, '', NULL, NULL, 2, 'system:user:delete', 1, 3),

    -- 角色管理的按钮权限
    (131, 13, '新增', NULL, '', NULL, NULL, 2, 'system:role:create', 1, 1),
    (132, 13, '修改', NULL, '', NULL, NULL, 2, 'system:role:update', 1, 2),
    (133, 13, '删除', NULL, '', NULL, NULL, 2, 'system:role:delete', 1, 3),

    -- 字典管理的按钮权限
    (141, 14, '新增', NULL, '', NULL, NULL, 2, 'system:dict:create', 1, 1),
    (142, 14, '修改', NULL, '', NULL, NULL, 2, 'system:dict:update', 1, 2),
    (143, 14, '删除', NULL, '', NULL, NULL, 2, 'system:dict:delete', 1, 3),

    -- 内容管理
    (21, 2, '文章管理', 'contentArticle', '/content/article', 'admin/content/article/index', 'EditPen', 1, 'content:article:list', 1, 1),
    (22, 2, '词条管理', 'contentWiki', '/content/wiki', 'admin/content/wiki/index', 'Collection', 1, 'content:wiki:list', 1, 2),
    (23, 2, '生活记录', 'contentLife', '/content/life', 'admin/content/life/index', 'Camera', 1, 'content:life:list', 1, 3),
    (24, 2, '作品管理', 'contentWork', '/content/work', 'admin/content/work/index', 'Star', 1, 'content:work:list', 1, 4),

    (211, 21, '发布', NULL, '', NULL, NULL, 2, 'content:article:publish', 1, 1),
    (212, 21, '删除', NULL, '', NULL, NULL, 2, 'content:article:delete', 1, 2),
    (221, 22, '新增', NULL, '', NULL, NULL, 2, 'content:wiki:create', 1, 1),
    (222, 22, '删除', NULL, '', NULL, NULL, 2, 'content:wiki:delete', 1, 2),

    -- 站点设置
    (31, 3, '关于我', 'siteProfile', '/site/profile', 'admin/site/profile/index', 'Avatar', 1, 'site:profile:update', 1, 1);

-- identity 序列校正
SELECT setval(pg_get_serial_sequence('sys_menu', 'id'), (SELECT max(id) FROM sys_menu));

-- -----------------------------------------------------------------------------
-- 4. 授权：admin 拥有全部菜单与权限点
-- -----------------------------------------------------------------------------
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT (SELECT id FROM sys_role WHERE code = 'admin'), m.id
FROM sys_menu m;

-- -----------------------------------------------------------------------------
-- 5. 字典
-- -----------------------------------------------------------------------------
INSERT INTO sys_dict_type (type_code, type_name, remark)
VALUES ('menuType', '菜单类型', '目录 / 菜单 / 按钮'),
       ('commonStatus', '通用状态', '启用 / 停用'),
       ('articleStatus', '文章状态', '草稿 / 已发布 / 已归档'),
       ('wikiStatus', '词条状态', '正常 / 下架'),
       ('icon', '菜单图标', 'Element Plus 图标名');

INSERT INTO sys_dict_item (type_code, item_label, item_value, sort, css_class)
VALUES ('menuType', '目录', '0', 1, 'primary'),
       ('menuType', '菜单', '1', 2, 'success'),
       ('menuType', '按钮', '2', 3, 'warning'),

       ('commonStatus', '正常', '1', 1, 'primary'),
       ('commonStatus', '停用', '0', 2, 'danger'),

       ('articleStatus', '草稿', '0', 1, 'info'),
       ('articleStatus', '已发布', '1', 2, 'success'),
       ('articleStatus', '已归档', '2', 3, 'warning'),

       ('wikiStatus', '正常', '1', 1, 'success'),
       ('wikiStatus', '下架', '0', 2, 'danger'),

       ('icon', 'Setting', 'Setting', 1, NULL),
       ('icon', 'Document', 'Document', 2, NULL),
       ('icon', 'Menu', 'Menu', 3, NULL),
       ('icon', 'User', 'User', 4, NULL),
       ('icon', 'Key', 'Key', 5, NULL),
       ('icon', 'Notebook', 'Notebook', 6, NULL),
       ('icon', 'Tickets', 'Tickets', 7, NULL),
       ('icon', 'EditPen', 'EditPen', 8, NULL),
       ('icon', 'Collection', 'Collection', 9, NULL),
       ('icon', 'Camera', 'Camera', 10, NULL),
       ('icon', 'Star', 'Star', 11, NULL),
       ('icon', 'Avatar', 'Avatar', 12, NULL),
       ('icon', 'Picture', 'Picture', 13, NULL),
       ('icon', 'Bell', 'Bell', 14, NULL);
