package com.watercraft.service.markdown;

import org.commonmark.Extension;
import org.commonmark.ext.autolink.AutolinkExtension;
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.ext.task.list.items.TaskListItemsExtension;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Markdown → 安全 HTML。
 *
 * <p>设计取舍（见 docs/01 D8）：**服务端渲染并落库**，读接口直接返回 HTML。
 * 好处是列表/详情页不用每次都渲染，且 XSS 过滤只在一个地方收口。
 *
 * <p>单例、无状态：{@code Parser} 与 {@code HtmlRenderer} 都是线程安全的。
 */
@Component
public class MarkdownRenderer {

    private final Parser parser;
    private final HtmlRenderer renderer;
    private final HtmlSanitizer sanitizer;

    public MarkdownRenderer(HtmlSanitizer sanitizer) {
        List<Extension> extensions = List.of(
                TablesExtension.create(),
                StrikethroughExtension.create(),
                AutolinkExtension.create(),
                TaskListItemsExtension.create()
        );
        this.parser = Parser.builder().extensions(extensions).build();
        this.renderer = HtmlRenderer.builder().extensions(extensions).build();
        this.sanitizer = sanitizer;
    }

    /**
     * @param markdown Markdown 原文，可为 null
     * @return 已消毒的 HTML 片段；空输入返回空串
     */
    public String render(String markdown) {
        if (markdown == null || markdown.isBlank()) {
            return "";
        }
        Node document = parser.parse(markdown);
        return sanitizer.clean(renderer.render(document));
    }
}
