package com.watercraft.service.support;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * slug 生成。
 *
 * <p>约定（docs/05 §5.2）：手填优先；留空时从标题生成，**保留中文**，
 * 空格与标点统一变成 {@code -}。理由是中文博客用中文 URL 很常见，
 * 强行转拼音会引入 pinyin4j 依赖，且多音字必然出错。
 *
 * <pre>
 * "你好 watercraft! 第一版"  →  "你好-watercraft-第一版"
 * "  Hello   World  "        →  "hello-world"
 * "!!!"                      →  ""（非法，交给调用方兜底）
 * </pre>
 */
public final class SlugUtils {

    /** 连续空白 */
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    /** 只保留：汉字、a-z、0-9、连字符 */
    private static final Pattern ILLEGAL = Pattern.compile("[^\\p{IsHan}a-z0-9-]");
    /** 连续连字符 */
    private static final Pattern MULTI_DASH = Pattern.compile("-{2,}");
    /** 首尾连字符 */
    private static final Pattern EDGE_DASH = Pattern.compile("^-+|-+$");

    private SlugUtils() {
    }

    /**
     * @param title     标题或名称
     * @param maxLength 最大长度（blog_category.slug / blog_tag.slug 是 64，blog_article.slug 是 200）
     * @return 合法 slug；无法生成时返回空串
     */
    public static String fromTitle(String title, int maxLength) {
        if (title == null || title.isBlank()) {
            return "";
        }
        String slug = WHITESPACE.matcher(title.trim()).replaceAll("-");
        slug = slug.toLowerCase(Locale.ROOT);
        slug = ILLEGAL.matcher(slug).replaceAll("-");
        slug = MULTI_DASH.matcher(slug).replaceAll("-");
        slug = EDGE_DASH.matcher(slug).replaceAll("");

        if (slug.length() > maxLength) {
            slug = slug.substring(0, maxLength);
            slug = EDGE_DASH.matcher(slug).replaceAll("");
        }
        return slug;
    }

    /** 缺省兜底：标题里一个字都提不出来时，用时间戳起一个 */
    public static String fallback() {
        return "post-" + System.currentTimeMillis();
    }
}
