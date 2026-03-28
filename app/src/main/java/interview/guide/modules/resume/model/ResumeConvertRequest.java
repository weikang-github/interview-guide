package interview.guide.modules.resume.model;

import lombok.Data;

/**
 * 简历转换请求DTO
 */
@Data
public class ResumeConvertRequest {
    /**
     * 简历ID
     */
    private Long resumeId;
    
    /**
     * 简历文本内容
     */
    private String resumeText;
}
