-- =============================================================================
-- watercraft · V16 关于页图集入库
--
-- 图集原来写死在 About.vue 的 const images 里，后台看不到也改不了。
-- 同 timeline 的处理方式：加一列 gallery（jsonb 字符串数组），把现有三张搬进去。
-- =============================================================================

ALTER TABLE site_profile
    ADD COLUMN gallery jsonb NOT NULL DEFAULT '[]'::jsonb;

COMMENT ON COLUMN site_profile.gallery IS '图集';

UPDATE site_profile
SET gallery = '[
  "/images/me1-960.webp",
  "/images/me2-960.webp",
  "/images/me3-960.webp"
]'::jsonb
WHERE id = 1;
