package com.watercraft.service.markdown;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Component;

/**
 * HTML 消毒（白名单）。
 *
 * <p>为什么必须有：Markdown 渲染出来的 HTML 最终会以 {@code v-html} 塞进页面。
 * 即使当前只有作者本人写内容，也不该给"一行 {@code <script>} 就能打穿整个站点"留口子 ——
 * 以后接了评论、复制粘贴了别人的 Markdown，这个口子就会变成真问题。
 *
 * <p>白名单在 {@link Safelist#relaxed()} 基础上：
 * <ul>
 *   <li>放行 {@code code/pre} 的 {@code class}（highlight.js 靠 {@code language-xxx} 上色）</li>
 *   <li>放行任务列表的 {@code input[type=checkbox][disabled]}</li>
 *   <li>图片只允许 http/https，禁掉 data: 与 javascript:</li>
 * </ul>
 */
@Component
public class HtmlSanitizer {

    private final Safelist safelist = Safelist.relaxed()
            .addTags("del", "ins", "input", "figure", "figcaption", "details", "summary")
            .addAttributes("code", "class")
            .addAttributes("pre", "class")
            .addAttributes("input", "type", "checked", "disabled")
            .addAttributes("a", "rel", "target")
            .addAttributes("th", "align")
            .addAttributes("td", "align")
            .addProtocols("img", "src", "http", "https");

    /** prettyPrint(false) 很关键：否则代码块的缩进和换行会被 jsoup 重新排版 */
    private final Document.OutputSettings outputSettings =
            new Document.OutputSettings().prettyPrint(false);

    public String clean(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        return Jsoup.clean(html, "", safelist, outputSettings);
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
}
