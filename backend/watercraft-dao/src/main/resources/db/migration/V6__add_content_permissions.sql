-- =============================================================================
-- watercraft · V6 补齐内容域权限点
--
-- 现状：V2 只种了 content:article:list / publish / delete，缺 create / update，
--       分类与标签管理也没有权限码。M2a 的写接口要用 @PreAuthorize，先补齐。
--
-- 约定不变：按钮就是权限点（type=2），挂在对应菜单下，由 sys_role_menu 授权。
-- =============================================================================

INSERT INTO sys_menu (id, parent_id, name, com_name, path, component, icon, type, access, is_show, order_num)
OVERRIDING SYSTEM VALUE
VALUES
    (213, 21, '新增', NULL, '', NULL, NULL, 2, 'content:article:create', 1, 3),
    (214, 21, '修改', NULL, '', NULL, NULL, 2, 'content:article:update', 1, 4),
    (215, 21, '分类管理', NULL, '', NULL, NULL, 2, 'content:category:manage', 1, 5),
    (216, 21, '标签管理', NULL, '', NULL, NULL, 2, 'content:tag:manage', 1, 6);

SELECT setval(pg_get_serial_sequence('sys_menu', 'id'), (SELECT max(id) FROM sys_menu));

-- 授权给 admin
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r
         JOIN sys_menu m ON m.id IN (213, 214, 215, 216)
WHERE r.code = 'admin';
