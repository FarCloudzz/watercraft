package com.watercraft.service.markdown;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Markdown 渲染 + 消毒的单元测试。
 *
 * <p>不启动 Spring：这两个类都是无状态纯函数，直接 new 就能测，跑得飞快。
 */
class MarkdownRendererTest {

    private final MarkdownRenderer renderer = new MarkdownRenderer(new HtmlSanitizer());

    @Test
    @DisplayName("基础语法：标题、粗体、段落")
    void rendersBasicMarkdown() {
        String html = renderer.render("# 标题\n\n这是**粗体**。");

        assertThat(html).contains("<h1>标题</h1>");
        assertThat(html).contains("<strong>粗体</strong>");
    }

    @Test
    @DisplayName("GFM 表格扩展生效")
    void rendersTables() {
        String html = renderer.render("| 列 A | 列 B |\n| --- | --- |\n| 1 | 2 |");

        assertThat(html).contains("<table>");
        assertThat(html).contains("<th>列 A</th>");
        assertThat(html).contains("<td>1</td>");
    }

    @Test
    @DisplayName("代码块保留 language-xxx class，供 highlight.js 上色")
    void keepsCodeLanguageClass() {
        String html = renderer.render("```java\nint a = 1;\n```");

        assertThat(html).contains("class=\"language-java\"");
        assertThat(html).contains("int a = 1;");
    }

    @Test
    @DisplayName("代码块的缩进与换行不被重新排版")
    void doesNotReformatCodeBlock() {
        String html = renderer.render("```\nline1\n    line2\n```");

        assertThat(html).contains("line1\n    line2");
    }

    @Test
    @DisplayName("删除线扩展生效")
    void rendersStrikethrough() {
        assertThat(renderer.render("~~删掉~~")).contains("<del>删掉</del>");
    }

    @Test
    @DisplayName("XSS：script 标签被剥离")
    void stripsScriptTag() {
        String html = renderer.render("正常内容\n\n<script>alert('xss')</script>\n\n结尾");

        assertThat(html).doesNotContain("<script");
        assertThat(html).doesNotContain("alert(");
        assertThat(html).contains("正常内容");
    }

    @Test
    @DisplayName("XSS：onclick 之类的事件属性被剥离")
    void stripsEventAttributes() {
        String html = renderer.render("<div onclick=\"steal()\">点我</div>");

        assertThat(html).doesNotContain("onclick");
        assertThat(html).contains("点我");
    }

    @Test
    @DisplayName("XSS：javascript: 链接不可用")
    void stripsJavascriptUrl() {
        String html = renderer.render("[点我](javascript:alert(1))");

        assertThat(html).doesNotContain("javascript:");
    }

    @Test
    @DisplayName("XSS：data: 协议的图片地址被剥掉")
    void rejectsDataUriImage() {
        String html = renderer.render("<img src=\"data:image/png;base64,AAAA\">");

        // jsoup 的行为是「删掉不安全的属性、保留标签」，所以断言属性而不是整个标签
        assertThat(html).doesNotContain("data:");
        assertThat(html).doesNotContain("base64");
    }

    @Test
    @DisplayName("正常的 https 图片保留")
    void keepsHttpsImage() {
        String html = renderer.render("<img src=\"https://example.com/a.png\" alt=\"图\">");

        assertThat(html).contains("src=\"https://example.com/a.png\"");
        assertThat(html).contains("alt=\"图\"");
    }

    @Test
    @DisplayName("站内相对路径的图片要保留（否则文章里的图全是空标签）")
    void keepsRelativeImageSrc() {
        String html = renderer.render("![极光](/api/uploads/2026/11/49/abc.jpg)");

        assertThat(html).contains("src=\"/api/uploads/2026/11/49/abc.jpg\"");
        assertThat(html).contains("alt=\"极光\"");
    }

    @Test
    @DisplayName("站内相对链接要保留")
    void keepsRelativeLink() {
        String html = renderer.render("[回到列表](/blog)");

        assertThat(html).contains("href=\"/blog\"");
    }

    @Test
    @DisplayName("取消勾选状态的任务列表可渲染")
    void rendersTaskList() {
        String html = renderer.render("- [x] 已完成\n- [ ] 未完成");

        assertThat(html).contains("type=\"checkbox\"");
    }

    @Test
    @DisplayName("空输入与 null 都返回空串")
    void handlesEmptyInput() {
        assertThat(renderer.render(null)).isEmpty();
        assertThat(renderer.render("")).isEmpty();
        assertThat(renderer.render("   \n  ")).isEmpty();
    }
}
