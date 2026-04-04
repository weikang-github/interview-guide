package interview.guide.modules.resume.service;

import interview.guide.common.ai.StructuredOutputInvoker;
import interview.guide.common.exception.BusinessException;
import interview.guide.common.exception.ErrorCode;
import interview.guide.infrastructure.markdown.MarkdownConversionService;
import interview.guide.modules.resume.model.*;
import interview.guide.modules.resume.repository.ResumeOptimizationRepository;
import interview.guide.modules.resume.repository.ResumeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 简历优化服务
 * Resume Optimization Service
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeOptimizationService {

    private final ChatClient chatClient;
    private final StructuredOutputInvoker structuredOutputInvoker;
    private final ResourceLoader resourceLoader;
    private final ResumeRepository resumeRepository;
    private final ResumeOptimizationRepository optimizationRepository;
    private final MarkdownConversionService markdownConversionService;

    private static final String OPTIMIZATION_SYSTEM_PROMPT_PATH = "classpath:prompts/resume-optimization-system.st";
    private static final String OPTIMIZATION_USER_PROMPT_PATH = "classpath:prompts/resume-optimization-user.st";
    private static final String POLISH_SYSTEM_PROMPT_PATH = "classpath:prompts/resume-polish-system.st";
    private static final String POLISH_USER_PROMPT_PATH = "classpath:prompts/resume-polish-user.st";

    /**
     * 获取简历的Markdown格式
     *
     * @param resumeId 简历ID
     * @return Markdown格式的简历内容
     */
    public String getMarkdown(Long resumeId) {
        ResumeEntity resume = resumeRepository.findById(resumeId)
            .orElseThrow(() -> new BusinessException(ErrorCode.RESUME_NOT_FOUND, "简历不存在"));

        String markdown = markdownConversionService.convertToMarkdown(resume.getResumeText());
        if (markdown.isEmpty()) {
            throw new BusinessException(ErrorCode.RESUME_PARSE_FAILED, "无法转换为Markdown格式");
        }
        return markdown;
    }

    /**
     * 保存编辑后的Markdown内容
     *
     * @param request 请求
     * @return 保存结果
     */
    @Transactional
    public ResumeOptimizationResponse saveMarkdown(MarkdownResumeRequest request) {
        ResumeEntity resume = resumeRepository.findById(request.getResumeId())
            .orElseThrow(() -> new BusinessException(ErrorCode.RESUME_NOT_FOUND, "简历不存在"));

        ResumeOptimizationEntity optimization = new ResumeOptimizationEntity();
        optimization.setResume(resume);
        optimization.setOriginalContent(resume.getResumeText());
        optimization.setOptimizedContent(request.getContent());
        optimization.setOptimizationType("MANUAL_EDIT");
        optimization.setAppliedSuggestions(new String[]{});
        optimization.setUserSelectedContent(null);

        optimizationRepository.save(optimization);
        log.info("手动编辑简历保存成功: resumeId={}, optimizationId={}", request.getResumeId(), optimization.getId());

        return new ResumeOptimizationResponse(optimization);
    }

    /**
     * 自动优化简历
     *
     * @param request 请求
     * @return 优化结果
     */
    @Transactional
    public ResumeOptimizationResponse autoOptimize(ResumeOptimizationRequest request) {
        ResumeEntity resume = resumeRepository.findById(request.getResumeId())
            .orElseThrow(() -> new BusinessException(ErrorCode.RESUME_NOT_FOUND, "简历不存在"));

        String systemPrompt = loadPrompt(OPTIMIZATION_SYSTEM_PROMPT_PATH);
        String userPrompt = loadPrompt(OPTIMIZATION_USER_PROMPT_PATH)
            .replace("{resumeContent}", resume.getResumeText())
            .replace("{selectedSuggestions}", String.join("\n", request.getSelectedSuggestions() != null ? request.getSelectedSuggestions() : List.of()));

        ResumeOptimizationResult result = structuredOutputInvoker.invoke(
            chatClient,
            systemPrompt,
            userPrompt,
            new BeanOutputConverter<>(ResumeOptimizationResult.class),
            ErrorCode.RESUME_OPTIMIZATION_FAILED,
            "简历优化失败: ",
            "简历优化",
            log
        );

        ResumeOptimizationEntity optimization = new ResumeOptimizationEntity();
        optimization.setResume(resume);
        optimization.setOriginalContent(resume.getResumeText());
        optimization.setOptimizedContent(result.optimizedContent());
        optimization.setOptimizationType("AUTO_OPTIMIZE");
        optimization.setAppliedSuggestions(request.getSelectedSuggestions() != null ? request.getSelectedSuggestions().toArray(new String[0]) : new String[0]);
        optimization.setUserSelectedContent(null);

        optimizationRepository.save(optimization);
        log.info("自动优化简历成功: resumeId={}, optimizationId={}", request.getResumeId(), optimization.getId());

        return new ResumeOptimizationResponse(optimization);
    }

    /**
     * 润色指定内容
     *
     * @param request 请求
     * @return 润色结果
     */
    @Transactional
    public ResumeOptimizationResponse polishContent(ResumeOptimizationRequest request) {
        ResumeEntity resume = resumeRepository.findById(request.getResumeId())
            .orElseThrow(() -> new BusinessException(ErrorCode.RESUME_NOT_FOUND, "简历不存在"));

        String systemPrompt = loadPrompt(POLISH_SYSTEM_PROMPT_PATH);
        String userPrompt = loadPrompt(POLISH_USER_PROMPT_PATH)
            .replace("{originalContent}", resume.getResumeText())
            .replace("{selectedContent}", request.getUserSelectedContent() != null ? request.getUserSelectedContent() : "")
            .replace("{customPrompt}", request.getCustomPrompt() != null ? request.getCustomPrompt() : "");

        ResumeOptimizationResult result = structuredOutputInvoker.invoke(
            chatClient,
            systemPrompt,
            userPrompt,
            new BeanOutputConverter<>(ResumeOptimizationResult.class),
            ErrorCode.RESUME_OPTIMIZATION_FAILED,
            "简历润色失败: ",
            "简历润色",
            log
        );

        ResumeOptimizationEntity optimization = new ResumeOptimizationEntity();
        optimization.setResume(resume);
        optimization.setOriginalContent(resume.getResumeText());
        optimization.setOptimizedContent(result.optimizedContent());
        optimization.setOptimizationType("POLISH");
        optimization.setAppliedSuggestions(new String[]{});
        optimization.setUserSelectedContent(request.getUserSelectedContent());

        optimizationRepository.save(optimization);
        log.info("润色简历成功: resumeId={}, optimizationId={}", request.getResumeId(), optimization.getId());

        return new ResumeOptimizationResponse(optimization);
    }

    /**
     * 获取优化历史
     *
     * @param resumeId 简历ID
     * @return 优化历史列表
     */
    public List<ResumeOptimizationResponse> getOptimizationHistory(Long resumeId) {
        ResumeEntity resume = resumeRepository.findById(resumeId)
            .orElseThrow(() -> new BusinessException(ErrorCode.RESUME_NOT_FOUND, "简历不存在"));

        List<ResumeOptimizationEntity> optimizations = optimizationRepository.findByResumeIdOrderByCreatedAtDesc(resumeId);
        return optimizations.stream()
            .map(ResumeOptimizationResponse::new)
            .toList();
    }

    /**
     * 加载提示词文件
     */
    private String loadPrompt(String path) {
        try {
            Resource resource = resourceLoader.getResource(path);
            return resource.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.PROMPT_LOAD_FAILED, "加载提示词文件失败: " + path);
        }
    }

    /**
     * 简历优化结果内部类
     */
    public record ResumeOptimizationResult(String optimizedContent) {
    }
}
