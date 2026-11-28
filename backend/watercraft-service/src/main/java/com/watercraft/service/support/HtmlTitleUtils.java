package com.watercraft.service.support;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

/**
 * HTML 小工具。
 *
 * <p>文章和词条的正文都是 Markdown 渲染出来的，而页面顶部已经单独显示了标题。
 * 如果作者又在正文第一行写了一遍 {@code # 标题}，页面上就会出现两个一样的标题。
 * 这里把「与标题完全一致的第一个 h1」去掉。
 *
 * <p>只处理**第一个**子元素，且必须与标题逐字相等 —— 不做模糊匹配，
 * 免得把作者真心想写的 h1 误删。
 */
public final class HtmlTitleUtils {

    private HtmlTitleUtils() {
    }

    /**
     * 去掉正文开头与标题重复的 h1。
     *
     * @param html  渲染后的 HTML 片段
     * @param title 页面标题
     * @return 处理后的 HTML；入参为空时原样返回
     */
    public static String stripLeadingTitle(String html, String title) {
        if (html == null || html.isBlank() || title == null) {
            return html;
        }
        Document document = Jsoup.parseBodyFragment(html);
        document.outputSettings().prettyPrint(false);

        Element first = document.body().children().first();
        if (first != null && "h1".equals(first.tagName())
                && first.text().trim().equals(title.trim())) {
            first.remove();
        }
        return document.body().html();
    }
}
