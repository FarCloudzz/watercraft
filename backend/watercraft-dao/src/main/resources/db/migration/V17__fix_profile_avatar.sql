-- =============================================================================
-- watercraft · V17 修掉指向不存在文件的头像
--
-- site_profile.avatar_url 种的是 /me1.jpg，但 public 下并没有这个文件（只有
-- /images/me1-960.webp 等），后台「关于我」里一直显示裂图。
-- 换成真实存在的图；之后可以在后台换成任意一张。
-- =============================================================================

UPDATE site_profile
SET avatar_url = '/images/me1-960.webp'
WHERE id = 1
  AND (avatar_url IS NULL OR avatar_url = '/me1.jpg');
