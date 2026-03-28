package interview.guide.modules.resume.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 简历优化响应
 * 包含优化后的简历内容和相关信息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResumeOptimizationResponse {
    
    /**
     * 原始简历内容（Markdown格式）
     */
    private String originalResumeMd;
    
    /**
     * 优化后的简历内容（Markdown格式）
     */
    private String optimizedResumeMd;
    
    /**
     * 优化说明
     */
    private String optimizationNotes;
    
    /**
     * 优化类型
     */
    private String optimizationType;
}
