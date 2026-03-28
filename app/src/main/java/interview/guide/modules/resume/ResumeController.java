package interview.guide.modules.resume;

import interview.guide.common.annotation.RateLimit;
import interview.guide.common.result.Result;
import interview.guide.modules.resume.model.ResumeDetailDTO;
import interview.guide.modules.resume.model.ResumeExportRequest;
import interview.guide.modules.resume.model.ResumeListItemDTO;
import interview.guide.modules.resume.model.ResumeOptimizationRequest;
import interview.guide.modules.resume.model.ResumeOptimizationResponse;
import interview.guide.modules.resume.service.ResumeDeleteService;
import interview.guide.modules.resume.service.ResumeExportService;
import interview.guide.modules.resume.service.ResumeHistoryService;
import interview.guide.modules.resume.service.ResumeOptimizationService;
import interview.guide.modules.resume.service.ResumeUploadService;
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
     * 获取简历的Markdown格式内容
     *
     * @param id 简历ID
     * @return Markdown格式的简历内容
     */
    @GetMapping("/api/resumes/{id}/markdown")
    public Result<String> getResumeAsMarkdown(@PathVariable Long id) {
        String markdownContent = optimizationService.getResumeAsMarkdown(id);
        return Result.success(markdownContent);
    }

    /**
     * 将文本内容转换为Markdown格式
     *
     * @param resumeText 简历文本内容
     * @return Markdown格式的简历内容
     */
    @PostMapping("/api/resumes/convert/markdown")
    public Result<String> convertToMarkdown(@RequestBody Map<String, String> request) {
        String resumeText = request.get("resumeText");
        String markdownContent = optimizationService.convertToMarkdown(resumeText);
        return Result.success(markdownContent);
    }

    /**
     * 全自动优化简历
     * 根据AI分析结果对简历进行全面优化
     *
     * @param request 优化请求参数
     * @return 优化后的简历内容和说明
     */
    @PostMapping("/api/resumes/optimize/full")
    @RateLimit(dimensions = {RateLimit.Dimension.GLOBAL, RateLimit.Dimension.IP}, count = 3)
    public Result<ResumeOptimizationResponse> optimizeResumeFull(@RequestBody ResumeOptimizationRequest request) {
        ResumeOptimizationResponse response = optimizationService.optimizeResume(request);
        return Result.success(response);
    }

    /**
     * 部分优化简历
     * 仅优化用户指定的简历部分
     *
     * @param request 优化请求参数
     * @return 优化后的简历内容和说明
     */
    @PostMapping("/api/resumes/optimize/partial")
    @RateLimit(dimensions = {RateLimit.Dimension.GLOBAL, RateLimit.Dimension.IP}, count = 5)
    public Result<ResumeOptimizationResponse> optimizeResumePartial(@RequestBody ResumeOptimizationRequest request) {
        ResumeOptimizationResponse response = optimizationService.partialOptimizeResume(request);
        return Result.success(response);
    }

    /**
     * 润色简历
     * 对简历内容进行语言表达优化
     *
     * @param request 优化请求参数
     * @return 润色后的简历内容和说明
     */
    @PostMapping("/api/resumes/optimize/polish")
    @RateLimit(dimensions = {RateLimit.Dimension.GLOBAL, RateLimit.Dimension.IP}, count = 5)
    public Result<ResumeOptimizationResponse> polishResume(@RequestBody ResumeOptimizationRequest request) {
        ResumeOptimizationResponse response = optimizationService.polishResume(request);
        return Result.success(response);
    }

    /**
     * 导出简历为指定格式
     * 支持PDF、Markdown、Word等格式
     *
     * @param request 导出请求参数
     * @return 导出的文件字节数组
     */
    @PostMapping("/api/resumes/export")
    @RateLimit(dimensions = {RateLimit.Dimension.GLOBAL, RateLimit.Dimension.IP}, count = 10)
    public ResponseEntity<byte[]> exportResume(@RequestBody ResumeExportRequest request) {
        try {
            byte[] fileBytes = exportService.exportResume(request);
            String filename = request.getFilename() != null ? request.getFilename() : "简历";
            String fileExtension = exportService.getFileExtension(request.getFormat());
            String fullFilename = URLEncoder.encode(filename + fileExtension, StandardCharsets.UTF_8);
            String mimeType = exportService.getMimeType(request.getFormat());

            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + fullFilename)
                .contentType(MediaType.parseMediaType(mimeType))
                .body(fileBytes);
        } catch (Exception e) {
            log.error("导出简历失败: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
        }
    }

}
