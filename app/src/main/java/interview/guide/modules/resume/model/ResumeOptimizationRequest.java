package interview.guide.modules.resume.model;

import java.util.List;

/**
 * 简历优化请求DTO
 * Resume Optimization Request DTO
 */
public class ResumeOptimizationRequest {

    private Long resumeId;
    private String optimizationType;
    private List<String> selectedSuggestions;
    private String userSelectedContent;
    private String customPrompt;

    public Long getResumeId() {
        return resumeId;
    }

    public void setResumeId(Long resumeId) {
        this.resumeId = resumeId;
    }

    public String getOptimizationType() {
        return optimizationType;
    }

    public void setOptimizationType(String optimizationType) {
        this.optimizationType = optimizationType;
    }

    public List<String> getSelectedSuggestions() {
        return selectedSuggestions;
    }

    public void setSelectedSuggestions(List<String> selectedSuggestions) {
        this.selectedSuggestions = selectedSuggestions;
    }

    public String getUserSelectedContent() {
        return userSelectedContent;
    }

    public void setUserSelectedContent(String userSelectedContent) {
        this.userSelectedContent = userSelectedContent;
    }

    public String getCustomPrompt() {
        return customPrompt;
    }

    public void setCustomPrompt(String customPrompt) {
        this.customPrompt = customPrompt;
    }
}
