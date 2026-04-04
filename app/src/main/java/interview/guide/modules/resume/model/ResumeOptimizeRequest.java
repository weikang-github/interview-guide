package interview.guide.modules.resume.model;

/**
 * 简历优化请求DTO
 * Resume Optimization Request DTO
 */
public class ResumeOptimizeRequest {
    private String resumeText;
    private String analysisResult;

    // Getters and Setters
    public String getResumeText() {
        return resumeText;
    }

    public void setResumeText(String resumeText) {
        this.resumeText = resumeText;
    }

    public String getAnalysisResult() {
        return analysisResult;
    }

    public void setAnalysisResult(String analysisResult) {
        this.analysisResult = analysisResult;
    }
}
