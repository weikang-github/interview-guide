package interview.guide.modules.resume.model;

import lombok.Data;

/**
 * 简历优化请求
 * 用于接收前端传递的简历优化参数
 */
@Data
public class ResumeOptimizationRequest {
    
    /**
     * 简历ID（可选，不传则使用resumeText）
     */
    private Long resumeId;
    
    /**
     * 简历文本内容
     */
    private String resumeText;
    
    /**
     * 优化类型：FULL_AUTO（全自动优化）、PARTIAL（部分优化）、POLISH（润色）
     */
    private String optimizationType;
    
    /**
     * 需要优化的部分（当optimizationType为PARTIAL时使用）
     */
    private String[] sections;
    
    /**
     * 自定义优化要求
     */
    private String customInstructions;
}
