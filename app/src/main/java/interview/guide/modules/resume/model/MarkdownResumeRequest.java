package interview.guide.modules.resume.model;

/**
 * Markdown简历请求DTO
 * Markdown Resume Request DTO
 */
public class MarkdownResumeRequest {

    private Long resumeId;
    private String content;

    public Long getResumeId() {
        return resumeId;
    }

    public void setResumeId(Long resumeId) {
        this.resumeId = resumeId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
