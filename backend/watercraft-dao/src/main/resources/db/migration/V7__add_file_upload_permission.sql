-- =============================================================================
-- watercraft · V7 补文件上传权限点
--
-- 上传是特权操作（占磁盘、SVG/HTML 可能带脚本），所以不开放给"登录即可"，
-- 而是单独一个权限码。目前只有 admin 有。
-- =============================================================================

INSERT INTO sys_menu (id, parent_id, name, com_name, path, component, icon, type, access, is_show, order_num)
OVERRIDING SYSTEM VALUE
VALUES (16, 1, '文件上传', NULL, '', NULL, NULL, 2, 'system:file:upload', 1, 99);

SELECT setval(pg_get_serial_sequence('sys_menu', 'id'), (SELECT max(id) FROM sys_menu));

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.id, 16 FROM sys_role r WHERE r.code = 'admin';
