package com.watercraft.service.markdown;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * HTML 消毒（白名单）。
 *
 * <p>为什么必须有：Markdown 渲染出来的 HTML 最终会以 {@code v-html} 塞进页面。
 * 即使当前只有作者本人写内容，也不该给"一行 {@code <script>} 就能打穿整个站点"留口子。
 *
 * <h3>为什么不使用 jsoup 的协议白名单</h3>
 * {@code Safelist.addProtocols("img", "src", "http", "https")} 在 baseUri 为空时
 * 会把**相对路径**（{@code /api/uploads/a.jpg}）一并判为不安全，直接把 {@code src}
 * 剥掉 —— 表现就是文章里的图片变成空标签。
 * <p>
 * 所以这里只让 jsoup 负责「标签与属性白名单」，URL 的合法性自己按
 * {@link #isSafeUrl(String)} 判断：站内相对路径、锚点、http(s)、mailto 放行，
 * 其余（{@code javascript:}、{@code data:} 等）一律去掉该属性。
 */
@Component
public class HtmlSanitizer {

    /** 标签白名单：Markdown 常见输出 + 少量 HTML 手写场景 */
    private final Safelist safelist = new Safelist()
            .addTags(
                    "p", "br", "hr", "div", "span",
                    "h1", "h2", "h3", "h4", "h5", "h6",
                    "blockquote", "pre", "code",
                    "ul", "ol", "li", "dl", "dt", "dd",
                    "strong", "b", "em", "i", "u", "s", "del", "ins", "mark", "sub", "sup", "small",
                    "table", "thead", "tbody", "tfoot", "tr", "th", "td", "caption", "colgroup", "col",
                    "a", "img", "figure", "figcaption", "details", "summary",
                    // 任务列表的复选框
                    "input")
            .addAttributes("a", "href", "title", "rel", "target")
            .addAttributes("img", "src", "alt", "title", "width", "height", "loading")
            .addAttributes("code", "class")
            .addAttributes("pre", "class")
            .addAttributes("input", "type", "checked", "disabled")
            .addAttributes("th", "align", "colspan", "rowspan")
            .addAttributes("td", "align", "colspan", "rowspan")
            .addAttributes("ol", "start");

    /** prettyPrint(false) 很关键：否则代码块的缩进和换行会被 jsoup 重新排版 */
    private final Document.OutputSettings outputSettings =
            new Document.OutputSettings().prettyPrint(false);

    public String clean(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }

        String cleaned = Jsoup.clean(html, "", safelist, outputSettings);

        // 第二道：自己校验 URL（见类注释，jsoup 的协议白名单对相对路径不友好）
        Document body = Jsoup.parseBodyFragment(cleaned);
        body.outputSettings().prettyPrint(false);

        for (Element img : body.select("img[src]")) {
            if (!isSafeUrl(img.attr("src"))) {
                img.removeAttr("src");
            }
        }
        for (Element link : body.select("a[href]")) {
            if (!isSafeUrl(link.attr("href"))) {
                link.removeAttr("href");
            }
        }

        return body.body().html();
    }

    /**
     * URL 是否安全。
     *
     * <p>放行：{@code /path}（站内绝对路径）、{@code #anchor}、{@code http(s)://}、{@code mailto:}。
     * 其它一律拒绝 —— 尤其 {@code javascript:} 与 {@code data:}。
     */
    private static boolean isSafeUrl(String url) {
        if (url == null) {
            return false;
        }
        String value = url.trim();
        if (value.isEmpty()) {
            return false;
        }
        if (value.startsWith("/") || value.startsWith("#")) {
            return true;
        }
        String lower = value.toLowerCase(Locale.ROOT);
        return lower.startsWith("http://")
                || lower.startsWith("https://")
                || lower.startsWith("mailto:");
    }

    /**
     * 从 HTML 里抽纯文本（用于自动摘要）。
     *
     * <p>一定要在 {@link #clean(String)} 之后调用：消毒已经丢掉了 {@code <script>} 及其内容，
     * 从这里取文本就不会把脚本源码带进摘要。
     */
    public String toPlainText(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        return Jsoup.parse(html).text();
    }

    /**
     * 抽摘要用的纯文本：在 {@link #toPlainText} 基础上再剔掉标题与代码块。
     *
     * <p>为什么剔：
     * <ul>
     *   <li>标题（h1~h6）在正文里是分隔，插进一段连续文本会变成半截话</li>
     *   <li>{@code <pre>} 是代码，放进摘要既占长度又读不懂</li>
     * </ul>
     */
    public String toSummaryText(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        Document document = Jsoup.parse(html);
        document.select("h1, h2, h3, h4, h5, h6, pre").remove();
        return document.text();
    }
}
