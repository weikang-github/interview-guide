package interview.guide.modules.resume;

import interview.guide.common.annotation.RateLimit;
import interview.guide.common.result.Result;
import interview.guide.modules.resume.model.ResumeDetailDTO;
import interview.guide.modules.resume.model.ResumeListItemDTO;
import interview.guide.modules.resume.model.ResumeOptimizeRequest;
import interview.guide.modules.resume.model.ResumeRefineRequest;
import interview.guide.modules.resume.service.ResumeDeleteService;
import interview.guide.modules.resume.service.ResumeHistoryService;
import interview.guide.modules.resume.service.ResumeUploadService;
import interview.guide.modules.resume.service.ResumeOptimizationService;
import interview.guide.modules.resume.service.ResumeExportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 简历控制器
 * Resume Controller for upload and analysis
 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class ResumeController {

    private final ResumeUploadService uploadService;
    private final ResumeDeleteService deleteService;
    private final ResumeHistoryService historyService;
    private final ResumeOptimizationService optimizationService;
    private final ResumeExportService exportService;
    private final interview.guide.modules.resume.service.ResumePersistenceService persistenceService;

    /**
     * 上传简历并获取分析结果
     *
     * @param file 简历文件（支持PDF、DOCX、DOC、TXT、MD等）
     * @return 简历分析结果，包含评分和建议
     */
    @PostMapping(value = "/api/resumes/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RateLimit(dimensions = {RateLimit.Dimension.GLOBAL, RateLimit.Dimension.IP}, count = 5)
    public Result<Map<String, Object>> uploadAndAnalyze(@RequestParam("file") MultipartFile file) {
        Map<String, Object> result = uploadService.uploadAndAnalyze(file);
        boolean isDuplicate = (Boolean) result.get("duplicate");
        if (isDuplicate) {
            return Result.success("检测到相同简历，已返回历史分析结果", result);
        }
        return Result.success(result);
    }

    /**
     * 获取所有简历列表
     */
    @GetMapping("/api/resumes")
    public Result<List<ResumeListItemDTO>> getAllResumes() {
        List<ResumeListItemDTO> resumes = historyService.getAllResumes();
        return Result.success(resumes);
    }

    /**
     * 获取简历详情（包含分析历史）
     */
    @GetMapping("/api/resumes/{id}/detail")
    public Result<ResumeDetailDTO> getResumeDetail(@PathVariable Long id) {
        ResumeDetailDTO detail = historyService.getResumeDetail(id);
        return Result.success(detail);
    }

    /**
     * 导出简历分析报告为PDF
     */
    @GetMapping("/api/resumes/{id}/export")
    public ResponseEntity<byte[]> exportAnalysisPdf(@PathVariable Long id) {
        try {
            var result = historyService.exportAnalysisPdf(id);
            String filename = URLEncoder.encode(result.filename(), StandardCharsets.UTF_8);

            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + filename)
                .contentType(MediaType.APPLICATION_PDF)
                .body(result.pdfBytes());
        } catch (Exception e) {
            log.error("导出PDF失败: resumeId={}", id, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 删除简历
     *
     * @param id 简历ID
     * @return 删除结果
     */
    @DeleteMapping("/api/resumes/{id}")
    public Result<Void> deleteResume(@PathVariable Long id) {
        deleteService.deleteResume(id);
        return Result.success(null);
    }

    /**
     * 重新分析简历（手动重试）
     * 用于分析失败后的重试
     *
     * @param id 简历ID
     * @return 结果
     */
    @PostMapping("/api/resumes/{id}/reanalyze")
    @RateLimit(dimensions = {RateLimit.Dimension.GLOBAL, RateLimit.Dimension.IP}, count = 2)
    public Result<Void> reanalyze(@PathVariable Long id) {
        uploadService.reanalyze(id);
        return Result.success(null);
    }

    /**
     * 健康检查接口
     */
    @GetMapping("/api/resumes/health")
    public Result<Map<String, String>> health() {
        return Result.success(Map.of(
            "status", "UP",
            "service", "AI Interview Platform - Resume Service"
        ));
    }

    /**
     * 将简历转换为MD格式
     *
     * @param resumeText 简历文本内容
     * @return MD格式的简历内容
     */
    @PostMapping("/api/resumes/convert")
    public Result<String> convertToMarkdown(@RequestBody String resumeText) {
        String markdownContent = optimizationService.convertToMarkdown(resumeText);
        return Result.success(markdownContent);
    }

    /**
     * 自动优化简历
     *
     * @param request 优化请求，包含简历文本和分析结果
     * @return 优化后的简历内容
     */
    @PostMapping("/api/resumes/optimize")
    public Result<String> autoOptimize(@RequestBody ResumeOptimizeRequest request) {
        String optimizedContent = optimizationService.autoOptimize(request.getResumeText(), request.getAnalysisResult());
        return Result.success(optimizedContent);
    }

    /**
     * 润色简历
     *
     * @param request 润色请求，包含简历文本、要润色的部分和润色建议
     * @return 润色后的简历内容
     */
    @PostMapping("/api/resumes/refine")
    public Result<String> refineResume(@RequestBody ResumeRefineRequest request) {
        String refinedContent = optimizationService.refineResume(request.getResumeText(), request.getSections(), request.getSuggestions());
        return Result.success(refinedContent);
    }

    /**
     * 导出简历
     *
     * @param format 导出格式 (pdf, md, doc)
     * @param resumeContent 简历内容
     * @return 导出的文件
     */
    @PostMapping("/api/resumes/export/{format}")
    public ResponseEntity<byte[]> exportResume(@PathVariable String format, @RequestBody String resumeContent) {
        try {
            byte[] fileBytes = exportService.exportResume(resumeContent, format);
            String filename = "resume." + format;
            String encodedFilename = java.net.URLEncoder.encode(filename, java.nio.charset.StandardCharsets.UTF_8);

            MediaType mediaType;
            switch (format.toLowerCase()) {
                case "pdf":
                    mediaType = MediaType.APPLICATION_PDF;
                    break;
                case "md":
                    mediaType = MediaType.TEXT_MARKDOWN;
                    break;
                case "doc":
                    mediaType = MediaType.APPLICATION_OCTET_STREAM;
                    break;
                default:
                    mediaType = MediaType.APPLICATION_OCTET_STREAM;
            }

            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedFilename)
                .contentType(mediaType)
                .body(fileBytes);
        } catch (Exception e) {
            log.error("导出简历失败: format={}", format, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 更新简历内容
     *
     * @param id 简历ID
     * @param resumeText 新的简历文本内容
     * @return 更新结果
     */
    @PutMapping("/api/resumes/{id}/content")
    public Result<Void> updateResumeContent(@PathVariable Long id, @RequestBody String resumeText) {
        persistenceService.updateResumeText(id, resumeText);
        return Result.success(null);
    }

}
