package interview.guide.modules.resume;

import interview.guide.common.annotation.RateLimit;
import interview.guide.common.result.Result;
import interview.guide.infrastructure.export.ResumeExportService;
import interview.guide.modules.resume.model.*;
import interview.guide.modules.resume.service.ResumeOptimizationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 简历优化控制器
 * Resume Optimization Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/resume-optimization")
@RequiredArgsConstructor
public class ResumeOptimizationController {

    private final ResumeOptimizationService optimizationService;
    private final ResumeExportService exportService;

    /**
     * 获取简历的Markdown格式
     *
     * @param resumeId 简历ID
     * @return Markdown格式的简历内容
     */
    @GetMapping("/{resumeId}/markdown")
    public Result<String> getMarkdown(@PathVariable Long resumeId) {
        String markdown = optimizationService.getMarkdown(resumeId);
        return Result.success(markdown);
    }

    /**
     * 保存编辑后的Markdown内容
     *
     * @param request 请求
     * @return 保存结果
     */
    @PostMapping("/markdown")
    @RateLimit(dimensions = {RateLimit.Dimension.GLOBAL, RateLimit.Dimension.IP}, count = 10)
    public Result<ResumeOptimizationResponse> saveMarkdown(@RequestBody MarkdownResumeRequest request) {
        ResumeOptimizationResponse response = optimizationService.saveMarkdown(request);
        return Result.success(response);
    }

    /**
     * 自动优化简历
     *
     * @param request 请求
     * @return 优化结果
     */
    @PostMapping("/auto-optimize")
    @RateLimit(dimensions = {RateLimit.Dimension.GLOBAL, RateLimit.Dimension.IP}, count = 5)
    public Result<ResumeOptimizationResponse> autoOptimize(@RequestBody ResumeOptimizationRequest request) {
        ResumeOptimizationResponse response = optimizationService.autoOptimize(request);
        return Result.success(response);
    }

    /**
     * 润色指定内容
     *
     * @param request 请求
     * @return 润色结果
     */
    @PostMapping("/polish")
    @RateLimit(dimensions = {RateLimit.Dimension.GLOBAL, RateLimit.Dimension.IP}, count = 5)
    public Result<ResumeOptimizationResponse> polishContent(@RequestBody ResumeOptimizationRequest request) {
        ResumeOptimizationResponse response = optimizationService.polishContent(request);
        return Result.success(response);
    }

    /**
     * 获取优化历史
     *
     * @param resumeId 简历ID
     * @return 优化历史列表
     */
    @GetMapping("/{resumeId}/history")
    public Result<List<ResumeOptimizationResponse>> getOptimizationHistory(@PathVariable Long resumeId) {
        List<ResumeOptimizationResponse> history = optimizationService.getOptimizationHistory(resumeId);
        return Result.success(history);
    }

    /**
     * 导出简历
     *
     * @param resumeId 简历ID
     * @param optimizationId 优化记录ID（可选）
     * @param format 导出格式（pdf, md, doc）
     * @return 导出的文件
     */
    @GetMapping("/{resumeId}/export")
    public ResponseEntity<byte[]> export(
        @PathVariable Long resumeId,
        @RequestParam(required = false) Long optimizationId,
        @RequestParam String format
    ) {
        try {
            ResumeExportService.ExportResult result = exportService.export(resumeId, optimizationId, format);
            String filename = URLEncoder.encode(result.filename(), StandardCharsets.UTF_8);

            MediaType mediaType = switch (format.toLowerCase()) {
                case "pdf" -> MediaType.APPLICATION_PDF;
                case "md" -> MediaType.TEXT_MARKDOWN;
                case "doc" -> MediaType.APPLICATION_OCTET_STREAM;
                default -> MediaType.APPLICATION_OCTET_STREAM;
            };

            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + filename)
                .contentType(mediaType)
                .body(result.content());
        } catch (Exception e) {
            log.error("导出简历失败: resumeId={}, format={}", resumeId, format, e);
            return ResponseEntity.internalServerError().build();
        }
    }
}
