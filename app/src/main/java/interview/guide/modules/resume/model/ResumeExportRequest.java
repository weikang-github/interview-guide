package interview.guide.modules.resume.model;

import lombok.Data;

/**
 * 简历导出请求DTO
 */
@Data
public class ResumeExportRequest {
    /**
     * 简历ID
     */
    private Long resumeId;
    
    /**
     * 简历内容
     */
    private String resumeContent;
    
    /**
     * 导出格式：pdf、md、doc
     */
    private String format;
    
    /**
     * 文件名
     */
    private String filename;
}
