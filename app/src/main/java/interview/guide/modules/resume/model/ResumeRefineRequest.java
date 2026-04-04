package interview.guide.modules.resume.model;

/**
 * 简历润色请求DTO
 * Resume Refine Request DTO
 */
public class ResumeRefineRequest {
    private String resumeText;
    private String sections;
    private String suggestions;

    // Getters and Setters
    public String getResumeText() {
        return resumeText;
    }

    public void setResumeText(String resumeText) {
        this.resumeText = resumeText;
    }

    public String getSections() {
        return sections;
    }

    public void setSections(String sections) {
        this.sections = sections;
    }

    public String getSuggestions() {
        return suggestions;
    }

    public void setSuggestions(String suggestions) {
        this.suggestions = suggestions;
    }
}
