package interview.guide.infrastructure.markdown;

import org.springframework.stereotype.Service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 简历转Markdown服务
 * Resume to Markdown Conversion Service
 */
@Service
public class MarkdownConversionService {

    private static final Pattern HEADER_PATTERN = Pattern.compile("^(.{1,20}):\\s*(.+)$", Pattern.MULTILINE);
    private static final Pattern BULLET_PATTERN = Pattern.compile("^[•\\-●]\\s*(.+)$", Pattern.MULTILINE);
    private static final Pattern PARAGRAPH_PATTERN = Pattern.compile("\\n\\n+");

    /**
     * 将普通文本简历转换为Markdown格式
     *
     * @param plainText 普通文本简历内容
     * @return Markdown格式的简历
     */
    public String convertToMarkdown(String plainText) {
        if (plainText == null || plainText.trim().isEmpty()) {
            return "";
        }

        StringBuilder markdown = new StringBuilder();
        String[] lines = plainText.split("\\r?\\n");
        boolean inSection = false;

        for (String line : lines) {
            String trimmedLine = line.trim();
            if (trimmedLine.isEmpty()) {
                if (inSection) {
                    markdown.append("\n\n");
                    inSection = false;
                }
                continue;
            }

            if (isHeader(trimmedLine)) {
                markdown.append("## ").append(trimmedLine).append("\n\n");
                inSection = true;
            } else if (isBulletPoint(trimmedLine)) {
                markdown.append("- ").append(extractBulletContent(trimmedLine)).append("\n");
                inSection = true;
            } else {
                markdown.append(trimmedLine).append("\n");
                inSection = true;
            }
        }

        return markdown.toString().trim();
    }

    /**
     * 判断一行是否为标题
     */
    private boolean isHeader(String line) {
        if (line.length() < 2 || line.length() > 30) {
            return false;
        }
        return line.matches("^[A-Za-z\\u4e00-\\u9fa5]+(\\s+[A-Za-z\\u4e00-\\u9fa5]+)*$");
    }

    /**
     * 判断一行是否为项目符号
     */
    private boolean isBulletPoint(String line) {
        return BULLET_PATTERN.matcher(line).matches();
    }

    /**
     * 提取项目符号内容
     */
    private String extractBulletContent(String line) {
        Matcher matcher = BULLET_PATTERN.matcher(line);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return line;
    }

    /**
     * 验证Markdown格式
     *
     * @param markdown Markdown内容
     * @return 验证结果
     */
    public boolean validateMarkdown(String markdown) {
        if (markdown == null || markdown.trim().isEmpty()) {
            return false;
        }
        return markdown.contains("#") || markdown.contains("- ") || markdown.contains("* ");
    }
}
