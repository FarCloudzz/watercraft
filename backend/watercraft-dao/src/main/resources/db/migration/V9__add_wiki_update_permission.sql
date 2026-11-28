-- =============================================================================
-- watercraft · V9 补齐词条权限点
--
-- V2 只种了 content:wiki:list / create / delete，没有 update。
-- M2b 的 PUT /wiki/entries/{id} 要用 @PreAuthorize("hasAuthority('content:wiki:update')")，先补上。
--
-- 沿用约定：按钮即权限点（type=2），挂在「词条管理」(id=22) 下面，由 sys_role_menu 授权。
-- =============================================================================

INSERT INTO sys_menu (id, parent_id, name, com_name, path, component, icon, type, access, is_show, order_num)
OVERRIDING SYSTEM VALUE
VALUES
    (224, 22, '修改', NULL, '', NULL, NULL, 2, 'content:wiki:update', 1, 2);

SELECT setval(pg_get_serial_sequence('sys_menu', 'id'), (SELECT max(id) FROM sys_menu));

-- 授权给 admin
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
         JOIN sys_menu m ON m.id IN (224)
WHERE r.code = 'admin';
