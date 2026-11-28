-- =============================================================================
-- watercraft · V13 文件管理入口
--
-- V2 只种了 system:file:upload（按钮级），没有"文件管理"这个菜单页，
-- 所以传上去的图在后台看不到。补一个菜单和删除权限点。
-- =============================================================================

INSERT INTO sys_menu (id, parent_id, name, com_name, path, component, icon, type, access, is_show, order_num)
OVERRIDING SYSTEM VALUE
VALUES
    (17, 1, '文件管理', NULL, '/admin/system/file', 'admin/system/file/index', NULL, 1, 'system:file:list', 1, 7),
    (171, 17, '删除', NULL, '', NULL, NULL, 2, 'system:file:delete', 1, 2);

SELECT setval(pg_get_serial_sequence('sys_menu', 'id'), (SELECT max(id) FROM sys_menu));

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
         JOIN sys_menu m ON m.id IN (17, 171)
WHERE r.code = 'admin';
