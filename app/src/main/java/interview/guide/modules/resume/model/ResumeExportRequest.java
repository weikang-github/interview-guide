package interview.guide.modules.resume.model;

import lombok.Data;

/**
 * 简历导出请求
 * 用于接收前端传递的简历导出参数
 */
@Data
public class ResumeExportRequest {
    
    /**
     * 简历ID（可选，不传则使用resumeText）
     */
    private Long resumeId;
    
    /**
     * 简历文本内容（Markdown格式）
     */
    private String resumeText;
    
    /**
     * 导出格式：PDF、MD、DOC
     */
    private String format;
    
    /**
     * 导出文件名（不含扩展名）
     */
    private String filename;
}
