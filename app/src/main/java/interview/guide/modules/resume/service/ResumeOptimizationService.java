package interview.guide.modules.resume.service;

import interview.guide.common.ai.StructuredOutputInvoker;
import interview.guide.common.exception.BusinessException;
import interview.guide.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 简历优化服务
 * 提供简历自动优化和内容润色功能
 */
@Slf4j
@Service
public class ResumeOptimizationService {

    private final ChatClient chatClient;
    private final PromptTemplate autoOptimizeSystemPrompt;
    private final PromptTemplate polishSystemPrompt;
    private final StructuredOutputInvoker structuredOutputInvoker;
    private final BeanOutputConverter<OptimizationResultDTO> outputConverter;

    // 简历优化结果DTO
    private record OptimizationResultDTO(
        String optimizedContent,
        String optimizationSummary,
        int improvementScore
    ) {}

    public ResumeOptimizationService(
            ChatClient.Builder chatClientBuilder,
            StructuredOutputInvoker structuredOutputInvoker,
            @Value("classpath:prompts/resume-optimize-auto.st") Resource autoOptimizeResource,
            @Value("classpath:prompts/resume-optimize-polish.st") Resource polishResource) throws IOException {
        this.chatClient = chatClientBuilder.build();
        this.structuredOutputInvoker = structuredOutputInvoker;
        this.autoOptimizeSystemPrompt = new PromptTemplate(autoOptimizeResource.getContentAsString(StandardCharsets.UTF_8));
        this.polishSystemPrompt = new PromptTemplate(polishResource.getContentAsString(StandardCharsets.UTF_8));
        this.outputConverter = new BeanOutputConverter<>(OptimizationResultDTO.class);
    }

    /**
     * 自动优化简历
     * 根据AI分析的建议自动优化简历内容
     * 
     * @param resumeText 原始简历文本
     * @param analysisSuggestions 简历分析建议（JSON格式或纯文本）
     * @return 优化后的简历内容和优化摘要
     */
    public OptimizationResult autoOptimizeResume(String resumeText, String analysisSuggestions) {
        log.info("开始自动优化简历，文本长度: {} 字符", resumeText.length());
        
        try {
            Map<String, Object> variables = new HashMap<>();
            variables.put("resumeText", resumeText);
            variables.put("analysisSuggestions", analysisSuggestions);
            
            String systemPrompt = autoOptimizeSystemPrompt.render(variables);
            String userPrompt = "请基于以上分析建议优化这份简历，使其更具竞争力。";
            
            String systemPromptWithFormat = systemPrompt + "\n\n" + outputConverter.getFormat();
            
            OptimizationResultDTO result = structuredOutputInvoker.invoke(
                chatClient,
                systemPromptWithFormat,
                userPrompt,
                outputConverter,
                ErrorCode.RESUME_ANALYSIS_FAILED,
                "简历自动优化失败：",
                "简历自动优化",
                log
            );
            
            return new OptimizationResult(
                result.optimizedContent(),
                result.optimizationSummary(),
                result.improvementScore()
            );
            
        } catch (Exception e) {
            log.error("简历自动优化失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "简历自动优化失败：" + e.getMessage());
        }
    }

    /**
     * 润色简历内容
     * 根据用户选择的内容进行针对性润色
     * 
     * @param resumeText 原始简历文本
     * @param selectedContent 用户选择的需要润色的内容
     * @param polishInstructions 润色指令（如："使这段经历更突出成果"）
     * @return 润色后的简历内容
     */
    public OptimizationResult polishResumeContent(String resumeText, String selectedContent, String polishInstructions) {
        log.info("开始润色简历内容");
        
        try {
            Map<String, Object> variables = new HashMap<>();
            variables.put("resumeText", resumeText);
            variables.put("selectedContent", selectedContent);
            variables.put("polishInstructions", polishInstructions);
            
            String systemPrompt = polishSystemPrompt.render(variables);
            String userPrompt = "请根据以上指令润色选中的简历内容。";
            
            String systemPromptWithFormat = systemPrompt + "\n\n" + outputConverter.getFormat();
            
            OptimizationResultDTO result = structuredOutputInvoker.invoke(
                chatClient,
                systemPromptWithFormat,
                userPrompt,
                outputConverter,
                ErrorCode.RESUME_ANALYSIS_FAILED,
                "简历润色失败：",
                "简历润色",
                log
            );
            
            return new OptimizationResult(
                result.optimizedContent(),
                result.optimizationSummary(),
                result.improvementScore()
            );
            
        } catch (Exception e) {
            log.error("简历润色失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "简历润色失败：" + e.getMessage());
        }
    }

    /**
     * 简历优化结果
     */
    public record OptimizationResult(
        String optimizedContent,
        String optimizationSummary,
        int improvementScore
    ) {}
}
