package com.example.gpustore.service;

import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ChatMarkdownFormatter {

    private static final Pattern INLINE_HEADING = Pattern.compile("(?<=[:.!?])[ \\t]+(#{1,4}[ \\t]+)");
    private static final Pattern INLINE_BOLD_BULLET = Pattern.compile("(?<=\\S)[ \\t]+-[ \\t]+(?=\\*\\*)");
    private static final Pattern HEADING_LINE = Pattern.compile("^#{1,4}\\s+(.*)$");
    private static final Pattern HR_LINE = Pattern.compile("^([-*_])\\s*\\1\\s*\\1[\\s\\-*_]*$");
    private static final Pattern BULLET_LINE = Pattern.compile("^(\\s*)([*\\-•])\\s+(.*)$");
    private static final Pattern NUMBERED_LINE = Pattern.compile("^(\\s*)\\d+[.)]\\s+(.*)$");
    private static final Pattern TABLE_SEP = Pattern.compile("^\\s*\\|?[\\s:\\-]+\\|[\\s:\\-|]*$");

    private static final Pattern CODE_PATTERN = Pattern.compile("`([^`]+)`");
    private static final Pattern LINK_PATTERN = Pattern.compile("\\[([^\\]]+)\\]\\(([^)\\s]+)\\)");
    private static final Pattern BOLD_ITALIC_PATTERN = Pattern.compile("\\*\\*\\*(.+?)\\*\\*\\*");
    private static final Pattern BOLD_STAR_PATTERN = Pattern.compile("\\*\\*(.+?)\\*\\*");
    private static final Pattern BOLD_UNDER_PATTERN = Pattern.compile("_{2}(.+?)_{2}");
    private static final Pattern ITALIC_STAR_PATTERN =
            Pattern.compile("(?<![*\\w])\\*([^\\s*](?:[^*]*?[^\\s*])?)\\*(?![*\\w])");

    public String toHtml(String rawMarkdown) {
        if (rawMarkdown == null || rawMarkdown.isBlank()) {
            return "";
        }

        // Normalize line endings and rescue inline headings/bullets if Gemini omits newlines
        String normalized = rawMarkdown.replace("\r\n", "\n").replace("\r", "\n");
        normalized = INLINE_HEADING.matcher(normalized).replaceAll("\n\n$1");
        normalized = INLINE_BOLD_BULLET.matcher(normalized).replaceAll("\n- ");

        String[] lines = normalized.split("\n", -1);
        StringBuilder html = new StringBuilder();
        List<String> paragraph = new ArrayList<>();
        String listTag = null;
        List<String> listItems = new ArrayList<>();

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String trimmed = line.trim();

            if (trimmed.isEmpty()) {
                flushParagraph(html, paragraph);
                listTag = flushList(html, listTag, listItems);
                continue;
            }

            // Markdown table
            if (line.contains("|") && i + 1 < lines.length && isTableSeparator(lines[i + 1])) {
                flushParagraph(html, paragraph);
                listTag = flushList(html, listTag, listItems);

                List<String> headers = splitTableCells(line);
                html.append("<div class=\"md-table-wrap\"><table class=\"md-table\"><thead><tr>");
                for (String h : headers) {
                    html.append("<th>").append(h).append("</th>");
                }
                html.append("</tr></thead><tbody>");

                i += 2;
                while (i < lines.length && lines[i].contains("|") && !lines[i].trim().isEmpty()) {
                    List<String> cells = splitTableCells(lines[i]);
                    html.append("<tr>");
                    for (String c : cells) {
                        html.append("<td>").append(c).append("</td>");
                    }
                    html.append("</tr>");
                    i++;
                }
                i--;
                html.append("</tbody></table></div>");
                continue;
            }

            // Heading (#, ##, ###, ####)
            Matcher headingMatcher = HEADING_LINE.matcher(trimmed);
            if (headingMatcher.matches()) {
                flushParagraph(html, paragraph);
                listTag = flushList(html, listTag, listItems);
                html.append("<h4 class=\"md-heading\">")
                        .append(formatInline(headingMatcher.group(1)))
                        .append("</h4>");
                continue;
            }

            // Horizontal divider (---, ***)
            if (HR_LINE.matcher(trimmed).matches()) {
                flushParagraph(html, paragraph);
                listTag = flushList(html, listTag, listItems);
                html.append("<hr class=\"md-hr\">");
                continue;
            }

            // Bullet list (*, -, •)
            Matcher bulletMatcher = BULLET_LINE.matcher(line);
            if (bulletMatcher.matches()) {
                flushParagraph(html, paragraph);
                if (!"ul".equals(listTag)) {
                    flushList(html, listTag, listItems);
                    listTag = "ul";
                }
                String indent = bulletMatcher.group(1);
                boolean isSub = indent.length() >= 2 || indent.contains("\t");
                String itemClass = isSub ? " class=\"md-sub-item\"" : "";
                listItems.add("<li" + itemClass + ">" + formatInline(bulletMatcher.group(3)) + "</li>");
                continue;
            }

            // Numbered list (1., 2.)
            Matcher numMatcher = NUMBERED_LINE.matcher(line);
            if (numMatcher.matches()) {
                flushParagraph(html, paragraph);
                if (!"ol".equals(listTag)) {
                    flushList(html, listTag, listItems);
                    listTag = "ol";
                }
                listItems.add("<li>" + formatInline(numMatcher.group(2)) + "</li>");
                continue;
            }

            // Indented continuation inside a list item
            if (listTag != null && !listItems.isEmpty() && (line.startsWith("  ") || line.startsWith("\t"))) {
                int lastIdx = listItems.size() - 1;
                String prev = listItems.get(lastIdx);
                if (prev.endsWith("</li>")) {
                    String updated = prev.substring(0, prev.length() - 5)
                            + "<br>" + formatInline(trimmed) + "</li>";
                    listItems.set(lastIdx, updated);
                }
                continue;
            }

            listTag = flushList(html, listTag, listItems);
            paragraph.add(formatInline(trimmed));
        }

        flushParagraph(html, paragraph);
        flushList(html, listTag, listItems);
        return html.toString();
    }

    private void flushParagraph(StringBuilder html, List<String> paragraph) {
        if (!paragraph.isEmpty()) {
            html.append("<p class=\"md-p\">")
                    .append(String.join("<br>", paragraph))
                    .append("</p>");
            paragraph.clear();
        }
    }

    private String flushList(StringBuilder html, String listTag, List<String> listItems) {
        if (listTag != null && !listItems.isEmpty()) {
            html.append("<").append(listTag).append(" class=\"md-list\">");
            for (String item : listItems) {
                html.append(item);
            }
            html.append("</").append(listTag).append(">");
        }
        listItems.clear();
        return null;
    }

    private boolean isTableSeparator(String line) {
        return line != null && line.contains("-") && TABLE_SEP.matcher(line).matches();
    }

    private List<String> splitTableCells(String line) {
        String trimmed = line.trim();
        if (trimmed.startsWith("|")) {
            trimmed = trimmed.substring(1);
        }
        if (trimmed.endsWith("|")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        String[] parts = trimmed.split("\\|", -1);
        List<String> cells = new ArrayList<>();
        for (String part : parts) {
            cells.add(formatInline(part.trim()));
        }
        return cells;
    }

    private String formatInline(String rawLine) {
        // Escape all raw HTML first so output is safe to render with th:utext / innerHTML
        String text = HtmlUtils.htmlEscape(rawLine);

        // Protect inline code spans
        List<String> codeTokens = new ArrayList<>();
        Matcher codeMatcher = CODE_PATTERN.matcher(text);
        StringBuffer codeBuf = new StringBuffer();
        while (codeMatcher.find()) {
            int idx = codeTokens.size();
            codeTokens.add("<code class=\"md-code\">" + codeMatcher.group(1) + "</code>");
            codeMatcher.appendReplacement(codeBuf, Matcher.quoteReplacement("%%CODE_" + idx + "%%"));
        }
        codeMatcher.appendTail(codeBuf);
        text = codeBuf.toString();

        // Safe links: http(s) or internal /gpu/{id}
        Matcher linkMatcher = LINK_PATTERN.matcher(text);
        StringBuffer linkBuf = new StringBuffer();
        while (linkMatcher.find()) {
            String label = linkMatcher.group(1);
            String url = linkMatcher.group(2);
            String unescaped = url.replace("&", "&");
            if (unescaped.matches("(?i)^https?://.+") || unescaped.matches("^/gpu/\\d+$")) {
                String anchor = "<a class=\"md-link\" href=\"" + url
                        + "\" target=\"_blank\" rel=\"noopener noreferrer\">" + label + "</a>";
                linkMatcher.appendReplacement(linkBuf, Matcher.quoteReplacement(anchor));
            } else {
                linkMatcher.appendReplacement(linkBuf, Matcher.quoteReplacement(label));
            }
        }
        linkMatcher.appendTail(linkBuf);
        text = linkBuf.toString();

        // Bold + italic, bold, italic
        text = BOLD_ITALIC_PATTERN.matcher(text).replaceAll("<strong><em>$1</em></strong>");
        text = BOLD_STAR_PATTERN.matcher(text).replaceAll("<strong>$1</strong>");
        text = BOLD_UNDER_PATTERN.matcher(text).replaceAll("<strong>$1</strong>");
        text = ITALIC_STAR_PATTERN.matcher(text).replaceAll("<em>$1</em>");

        // Strip any leftover unmatched double stars
        text = text.replace("**", "");

        // Restore inline code spans
        for (int i = 0; i < codeTokens.size(); i++) {
            text = text.replace("%%CODE_" + i + "%%", codeTokens.get(i));
        }
        return text;
    }
}