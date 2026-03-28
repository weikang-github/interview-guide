package interview.guide.modules.resume.model;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 简历优化响应DTO
 */
@Data
@AllArgsConstructor
public class ResumeOptimizeResponse {
    /**
     * 优化后的简历内容
     */
    private String optimizedContent;
    
    /**
     * 优化摘要
     */
    private String optimizationSummary;
    
    /**
     * 改进分数
     */
    private int improvementScore;
}
