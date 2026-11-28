-- =============================================================================
-- watercraft · V12 生活 / 作品 的增删改权限点
--
-- V2 只给这两个模块种了 list（菜单本身），没有按钮级权限点。
-- 后台的编辑器要用 @PreAuthorize，先补齐。
-- =============================================================================

INSERT INTO sys_menu (id, parent_id, name, com_name, path, component, icon, type, access, is_show, order_num)
OVERRIDING SYSTEM VALUE
VALUES
    (225, 23, '新增', NULL, '', NULL, NULL, 2, 'content:life:create', 1, 2),
    (226, 23, '修改', NULL, '', NULL, NULL, 2, 'content:life:update', 1, 3),
    (227, 23, '删除', NULL, '', NULL, NULL, 2, 'content:life:delete', 1, 4),
    (228, 24, '新增', NULL, '', NULL, NULL, 2, 'content:work:create', 1, 2),
    (229, 24, '修改', NULL, '', NULL, NULL, 2, 'content:work:update', 1, 3),
    (230, 24, '删除', NULL, '', NULL, NULL, 2, 'content:work:delete', 1, 4);

SELECT setval(pg_get_serial_sequence('sys_menu', 'id'), (SELECT max(id) FROM sys_menu));

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
         JOIN sys_menu m ON m.id IN (225, 226, 227, 228, 229, 230)
WHERE r.code = 'admin';
