package interview.guide.modules.resume;

import interview.guide.common.annotation.RateLimit;
import interview.guide.common.result.Result;
import interview.guide.infrastructure.export.PdfExportService;
import interview.guide.modules.resume.model.*;
import interview.guide.modules.resume.service.*;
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
    private final ResumeMarkdownConverterService markdownConverterService;
    private final ResumeOptimizationService optimizationService;
    private final PdfExportService exportService;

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
     * 将简历转换为Markdown格式
     * 
     * @param request 转换请求，包含简历ID或简历文本
     * @return 转换后的Markdown格式简历
     */
    @PostMapping("/api/resumes/convert/markdown")
    @RateLimit(dimensions = {RateLimit.Dimension.GLOBAL, RateLimit.Dimension.IP}, count = 10)
    public Result<String> convertToMarkdown(@RequestBody ResumeConvertRequest request) {
        log.info("收到简历转Markdown请求");
        
        String resumeText;
        if (request.getResumeId() != null) {
            // 如果提供了简历ID，从历史记录中获取简历内容
            ResumeDetailDTO detail = historyService.getResumeDetail(request.getResumeId());
            resumeText = detail.getResumeText();
        } else {
            resumeText = request.getResumeText();
        }
        
        String markdownContent = markdownConverterService.convertToMarkdown(resumeText);
        return Result.success(markdownContent);
    }

    /**
     * 自动优化简历
     * 根据AI分析的建议自动优化简历内容
     * 
     * @param request 优化请求，包含简历内容和分析建议
     * @return 优化后的简历内容和优化摘要
     */
    @PostMapping("/api/resumes/optimize/auto")
    @RateLimit(dimensions = {RateLimit.Dimension.GLOBAL, RateLimit.Dimension.IP}, count = 5)
    public Result<ResumeOptimizeResponse> autoOptimizeResume(@RequestBody ResumeOptimizeRequest request) {
        log.info("收到简历自动优化请求");
        
        String resumeText;
        if (request.getResumeId() != null) {
            ResumeDetailDTO detail = historyService.getResumeDetail(request.getResumeId());
            resumeText = detail.getResumeText();
        } else {
            resumeText = request.getResumeText();
        }
        
        ResumeOptimizationService.OptimizationResult result = optimizationService.autoOptimizeResume(
            resumeText, 
            request.getAnalysisSuggestions()
        );
        
        return Result.success(new ResumeOptimizeResponse(
            result.optimizedContent(),
            result.optimizationSummary(),
            result.improvementScore()
        ));
    }

    /**
     * 润色简历内容
     * 根据用户选择的内容进行针对性润色
     * 
     * @param request 润色请求，包含简历内容、选中内容和润色指令
     * @return 润色后的简历内容
     */
    @PostMapping("/api/resumes/optimize/polish")
    @RateLimit(dimensions = {RateLimit.Dimension.GLOBAL, RateLimit.Dimension.IP}, count = 10)
    public Result<ResumeOptimizeResponse> polishResumeContent(@RequestBody ResumeOptimizeRequest request) {
        log.info("收到简历润色请求");
        
        String resumeText;
        if (request.getResumeId() != null) {
            ResumeDetailDTO detail = historyService.getResumeDetail(request.getResumeId());
            resumeText = detail.getResumeText();
        } else {
            resumeText = request.getResumeText();
        }
        
        ResumeOptimizationService.OptimizationResult result = optimizationService.polishResumeContent(
            resumeText,
            request.getSelectedContent(),
            request.getPolishInstructions()
        );
        
        return Result.success(new ResumeOptimizeResponse(
            result.optimizedContent(),
            result.optimizationSummary(),
            result.improvementScore()
        ));
    }

    /**
     * 导出简历为多种格式
     * 
     * @param request 导出请求，包含简历内容、导出格式和文件名
     * @return 导出的文件字节数组
     */
    @PostMapping("/api/resumes/export")
    @RateLimit(dimensions = {RateLimit.Dimension.GLOBAL, RateLimit.Dimension.IP}, count = 10)
    public ResponseEntity<byte[]> exportResume(@RequestBody ResumeExportRequest request) {
        log.info("收到简历导出请求，格式: {}", request.getFormat());
        
        try {
            String resumeContent;
            if (request.getResumeId() != null) {
                ResumeDetailDTO detail = historyService.getResumeDetail(request.getResumeId());
                resumeContent = detail.getResumeText();
            } else {
                resumeContent = request.getResumeContent();
            }
            
            String filename = request.getFilename() != null ? request.getFilename() : "resume";
            byte[] fileBytes;
            String contentType;
            String fileExtension;
            
            switch (request.getFormat().toLowerCase()) {
                case "pdf":
                    fileBytes = exportService.exportResumeToPdf(resumeContent, filename);
                    contentType = MediaType.APPLICATION_PDF_VALUE;
                    fileExtension = ".pdf";
                    break;
                case "md":
                case "markdown":
                    fileBytes = exportService.exportResumeToMarkdown(resumeContent);
                    contentType = "text/markdown";
                    fileExtension = ".md";
                    break;
                case "doc":
                case "docx":
                    fileBytes = exportService.exportResumeToDoc(resumeContent, filename);
                    contentType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
                    fileExtension = ".docx";
                    break;
                default:
                    throw new IllegalArgumentException("不支持的导出格式: " + request.getFormat());
            }
            
            String encodedFilename = URLEncoder.encode(filename + fileExtension, StandardCharsets.UTF_8);
            
            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedFilename)
                .header(HttpHeaders.CONTENT_TYPE, contentType)
                .body(fileBytes);
                
        } catch (Exception e) {
            log.error("导出简历失败: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
        }
    }
}

