package interview.guide.modules.resume.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 简历Markdown转换服务
 * 将解析后的简历文本转换为结构化的Markdown格式
 */
@Slf4j
@Service
public class ResumeMarkdownConverterService {

    /**
     * 将简历文本转换为Markdown格式
     * 
     * @param resumeText 解析后的简历文本内容
     * @return 结构化的Markdown格式简历
     */
    public String convertToMarkdown(String resumeText) {
        log.info("开始将简历文本转换为Markdown格式，文本长度: {} 字符", resumeText.length());
        
        if (resumeText == null || resumeText.trim().isEmpty()) {
            return "";
        }

        StringBuilder markdown = new StringBuilder();
        
        // 添加简历标题
        markdown.append("# 个人简历\n\n");
        
        // 将文本按段落分割并处理
        String[] paragraphs = resumeText.split("\\n\\s*\\n");
        
        for (String paragraph : paragraphs) {
            String trimmedParagraph = paragraph.trim();
            if (trimmedParagraph.isEmpty()) {
                continue;
            }
            
            // 尝试识别常见的简历标题并转换为Markdown标题
            String processed = processParagraph(trimmedParagraph);
            markdown.append(processed).append("\n\n");
        }
        
        log.info("简历转Markdown完成");
        return markdown.toString();
    }

    /**
     * 处理单个段落，识别并转换为合适的Markdown格式
     * 
     * @param paragraph 原始段落文本
     * @return 处理后的Markdown段落
     */
    private String processParagraph(String paragraph) {
        // 识别常见的简历标题关键词
        String lowerParagraph = paragraph.toLowerCase();
        
        // 个人信息相关标题
        if (isPersonalInfoHeader(lowerParagraph)) {
            return "## " + capitalizeFirstLetter(paragraph);
        }
        
        // 教育背景相关标题
        if (isEducationHeader(lowerParagraph)) {
            return "## " + capitalizeFirstLetter(paragraph);
        }
        
        // 工作经验相关标题
        if (isExperienceHeader(lowerParagraph)) {
            return "## " + capitalizeFirstLetter(paragraph);
        }
        
        // 项目经验相关标题
        if (isProjectHeader(lowerParagraph)) {
            return "## " + capitalizeFirstLetter(paragraph);
        }
        
        // 技能相关标题
        if (isSkillHeader(lowerParagraph)) {
            return "## " + capitalizeFirstLetter(paragraph);
        }
        
        // 其他可能的二级标题
        if (isOtherSectionHeader(lowerParagraph)) {
            return "## " + capitalizeFirstLetter(paragraph);
        }
        
        // 识别列表项（以•、-、*开头的行）
        if (paragraph.matches("^[•\\-*]\\s*.+$")) {
            return paragraph;
        }
        
        // 识别日期范围格式（如2020-2023）
        if (paragraph.matches(".*\\d{4}\\s*[-–]\\s*\\d{4}.*")) {
            return "**" + paragraph + "**";
        }
        
        // 普通段落
        return paragraph;
    }

    /**
     * 判断是否是个人信息相关标题
     */
    private boolean isPersonalInfoHeader(String text) {
        return text.contains("基本信息") || text.contains("个人信息") || 
               text.contains("联系方式") || text.contains("姓名") ||
               text.contains("电话") || text.contains("邮箱");
    }

    /**
     * 判断是否是教育背景相关标题
     */
    private boolean isEducationHeader(String text) {
        return text.contains("教育") || text.contains("学历") || 
               text.contains("学位") || text.contains("学校") ||
               text.contains("专业");
    }

    /**
     * 判断是否是工作经验相关标题
     */
    private boolean isExperienceHeader(String text) {
        return text.contains("工作") || text.contains("经验") || 
               text.contains("经历") || text.contains("任职") ||
               text.contains("公司");
    }

    /**
     * 判断是否是项目经验相关标题
     */
    private boolean isProjectHeader(String text) {
        return text.contains("项目") || text.contains("作品") || 
               text.contains("职责") || text.contains("成果");
    }

    /**
     * 判断是否是技能相关标题
     */
    private boolean isSkillHeader(String text) {
        return text.contains("技能") || text.contains("技术") || 
               text.contains("能力") || text.contains("特长") ||
               text.contains("语言");
    }

    /**
     * 判断是否是其他可能的简历章节标题
     */
    private boolean isOtherSectionHeader(String text) {
        return text.contains("证书") || text.contains("获奖") || 
               text.contains("荣誉") || text.contains("自我评价") ||
               text.contains("求职意向") || text.contains("目标");
    }

    /**
     * 将字符串首字母大写
     */
    private String capitalizeFirstLetter(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return text.substring(0, 1).toUpperCase() + text.substring(1);
    }
}
