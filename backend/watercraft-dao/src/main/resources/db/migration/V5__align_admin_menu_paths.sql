-- =============================================================================
-- watercraft · V5 后台菜单路径对齐 + 新增「概览」
--
-- 背景：V2 种下的菜单路径是 /system/menu 这种裸路径，但前端后台挂在 /admin 下。
--       与其在前端到处拼前缀，不如让 sys_menu.path 直接等于**最终 URL**：
--       数据库里看到的就是浏览器地址栏里的。
--
-- 同时补一个「概览」作为后台首页（/admin 的 redirect 目标）。
-- =============================================================================

-- 1) 已有菜单统一加 /admin 前缀（目录与菜单，不动按钮）
UPDATE sys_menu
SET path = '/admin' || path
WHERE is_deleted = 0
  AND type IN (0, 1)
  AND path LIKE '/%'
  AND path NOT LIKE '/admin/%';

-- 2) 新增「概览」菜单（后台首页，挂在根级）
--    注意 OVERRIDING SYSTEM VALUE：id 是 GENERATED ALWAYS 标识列，显式指定值必须加这句
INSERT INTO sys_menu (id, parent_id, name, com_name, path, component, icon, type, access, is_show, order_num)
OVERRIDING SYSTEM VALUE
VALUES (4, 0, '概览', 'adminDashboard', '/admin/dashboard', 'admin/dashboard/index', 'HomeFilled', 1, 'admin:dashboard', 1, 0);

SELECT setval(pg_get_serial_sequence('sys_menu', 'id'), (SELECT max(id) FROM sys_menu));

-- 3) 授权给 admin 角色
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.id, 4 FROM sys_role r WHERE r.code = 'admin';
