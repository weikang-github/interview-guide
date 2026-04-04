package interview.guide.modules.resume.model;

/**
 * 简历导出请求DTO
 * Resume Export Request DTO
 */
public class ResumeExportRequest {

    private Long resumeId;
    private Long optimizationId;
    private String format;
    private String content;

    public Long getResumeId() {
        return resumeId;
    }

    public void setResumeId(Long resumeId) {
        this.resumeId = resumeId;
    }

    public Long getOptimizationId() {
        return optimizationId;
    }

    public void setOptimizationId(Long optimizationId) {
        this.optimizationId = optimizationId;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
