package interview.guide.modules.resume.model;

import java.time.LocalDateTime;

/**
 * 简历优化响应DTO
 * Resume Optimization Response DTO
 */
public class ResumeOptimizationResponse {

    private Long id;
    private Long resumeId;
    private String originalContent;
    private String optimizedContent;
    private String optimizationType;
    private LocalDateTime createdAt;

    public ResumeOptimizationResponse() {
    }

    public ResumeOptimizationResponse(ResumeOptimizationEntity entity) {
        this.id = entity.getId();
        this.resumeId = entity.getResume().getId();
        this.originalContent = entity.getOriginalContent();
        this.optimizedContent = entity.getOptimizedContent();
        this.optimizationType = entity.getOptimizationType();
        this.createdAt = entity.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getResumeId() {
        return resumeId;
    }

    public void setResumeId(Long resumeId) {
        this.resumeId = resumeId;
    }

    public String getOriginalContent() {
        return originalContent;
    }

    public void setOriginalContent(String originalContent) {
        this.originalContent = originalContent;
    }

    public String getOptimizedContent() {
        return optimizedContent;
    }

    public void setOptimizedContent(String optimizedContent) {
        this.optimizedContent = optimizedContent;
    }

    public String getOptimizationType() {
        return optimizationType;
    }

    public void setOptimizationType(String optimizationType) {
        this.optimizationType = optimizationType;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
