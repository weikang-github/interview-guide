package interview.guide.modules.resume.model;

import lombok.Data;

/**
 * 简历优化请求DTO
 */
@Data
public class ResumeOptimizeRequest {
    /**
     * 简历ID
     */
    private Long resumeId;
    
    /**
     * 简历文本内容
     */
    private String resumeText;
    
    /**
     * 分析建议
     */
    private String analysisSuggestions;
    
    /**
     * 用户选择的需要润色的内容
     */
    private String selectedContent;
    
    /**
     * 润色指令
     */
    private String polishInstructions;
    
    /**
     * 优化类型：auto（自动优化）或 polish（手动润色）
     */
    private String optimizeType;
}
