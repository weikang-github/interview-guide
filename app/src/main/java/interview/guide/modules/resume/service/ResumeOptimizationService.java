package interview.guide.modules.resume.service;

import interview.guide.common.ai.StructuredOutputInvoker;
import interview.guide.common.exception.BusinessException;
import interview.guide.common.exception.ErrorCode;
import interview.guide.modules.resume.model.ResumeOptimizationRequest;
import interview.guide.modules.resume.model.ResumeOptimizationResponse;
import interview.guide.modules.resume.repository.ResumeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
 * 提供简历转Markdown、AI自动优化、部分内容润色等功能
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeOptimizationService {

    private static final Logger log = LoggerFactory.getLogger(ResumeOptimizationService.class);

    private final ChatClient.Builder chatClientBuilder;
    private final StructuredOutputInvoker structuredOutputInvoker;
    private final ResumeRepository resumeRepository;
    private final ResumeParseService resumeParseService;
    private final ResumePersistenceService persistenceService;

    private PromptTemplate convertToMdSystemPromptTemplate;
    private PromptTemplate optimizeResumeSystemPromptTemplate;
    private PromptTemplate polishResumeSystemPromptTemplate;
    private PromptTemplate userPromptTemplate;

    /**
     * 优化响应DTO，用于接收AI返回的结构化数据
     */
    private record OptimizationResponseDTO(
        String optimizedContent,
        String optimizationNotes
    ) {}

    /**
     * 初始化Prompt模板
     */
    public void initializePromptTemplates(
        @Value("classpath:prompts/resume-convert-md-system.st") Resource convertMdSystemResource,
        @Value("classpath:prompts/resume-optimize-system.st") Resource optimizeSystemResource,
        @Value("classpath:prompts/resume-polish-system.st") Resource polishSystemResource,
        @Value("classpath:prompts/resume-optimize-user.st") Resource userPromptResource
    ) throws IOException {
        this.convertToMdSystemPromptTemplate = new PromptTemplate(convertMdSystemResource.getContentAsString(StandardCharsets.UTF_8));
        this.optimizeResumeSystemPromptTemplate = new PromptTemplate(optimizeSystemResource.getContentAsString(StandardCharsets.UTF_8));
        this.polishResumeSystemPromptTemplate = new PromptTemplate(polishSystemResource.getContentAsString(StandardCharsets.UTF_8));
        this.userPromptTemplate = new PromptTemplate(userPromptResource.getContentAsString(StandardCharsets.UTF_8));
    }

    /**
     * 将简历转换为Markdown格式
     * 
     * @param resumeText 原始简历文本
     * @return Markdown格式的简历内容
     */
    public String convertToMarkdown(String resumeText) {
        log.info("开始将简历转换为Markdown格式，文本长度: {} 字符", resumeText.length());
        
        try {
            ChatClient chatClient = chatClientBuilder.build();
            BeanOutputConverter<String> outputConverter = new BeanOutputConverter<>(String.class);
            
            String systemPrompt = convertToMdSystemPromptTemplate.render();
            Map<String, Object> variables = new HashMap<>();
            variables.put("resumeText", resumeText);
            String userPrompt = userPromptTemplate.render(variables);
            
            String systemPromptWithFormat = systemPrompt + "\n\n请直接返回Markdown格式的简历内容，不要添加任何额外的解释或说明。";
            
            String result = chatClient.prompt()
                .system(systemPromptWithFormat)
                .user(userPrompt)
                .call()
                .content();
            
            log.info("简历转换为Markdown格式完成");
            return result;
            
        } catch (Exception e) {
            log.error("简历转换为Markdown失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "简历转换失败：" + e.getMessage());
        }
    }

    /**
     * 根据简历ID获取简历内容并转换为Markdown
     * 
     * @param resumeId 简历ID
     * @return Markdown格式的简历内容
     */
    public String getResumeAsMarkdown(Long resumeId) {
        log.info("获取简历ID: {} 的Markdown内容", resumeId);
        
        var resumeEntity = resumeRepository.findById(resumeId)
            .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "简历不存在"));
        
        String resumeText = resumeEntity.getResumeText();
        if (resumeText == null || resumeText.isBlank()) {
            // 如果没有解析的文本，尝试重新解析
            log.info("简历文本为空，尝试重新解析存储的文件");
            resumeText = resumeParseService.downloadAndParseContent(
                resumeEntity.getStorageKey(),
                resumeEntity.getOriginalFilename()
            );
        }
        
        return convertToMarkdown(resumeText);
    }

    /**
     * 全自动优化简历
     * 
     * @param request 优化请求
     * @return 优化结果
     */
    public ResumeOptimizationResponse optimizeResume(ResumeOptimizationRequest request) {
        log.info("开始优化简历，优化类型: {}", request.getOptimizationType());
        
        String resumeText = getResumeText(request);
        String originalMd = convertToMarkdown(resumeText);
        
        try {
            ChatClient chatClient = chatClientBuilder.build();
            BeanOutputConverter<OptimizationResponseDTO> outputConverter = 
                new BeanOutputConverter<>(OptimizationResponseDTO.class);
            
            String systemPrompt = optimizeResumeSystemPromptTemplate.render();
            Map<String, Object> variables = new HashMap<>();
            variables.put("resumeText", originalMd);
            variables.put("customInstructions", request.getCustomInstructions() != null ? 
                request.getCustomInstructions() : "");
            String userPrompt = userPromptTemplate.render(variables);
            
            String systemPromptWithFormat = systemPrompt + "\n\n" + outputConverter.getFormat();
            
            OptimizationResponseDTO dto = structuredOutputInvoker.invoke(
                chatClient,
                systemPromptWithFormat,
                userPrompt,
                outputConverter,
                ErrorCode.INTERNAL_ERROR,
                "简历优化失败：",
                "简历优化",
                log
            );

            // 如果提供了简历ID，则保存优化结果到数据库
            if (request.getResumeId() != null) {
                persistenceService.saveOptimizationResult(
                    request.getResumeId(),
                    dto.optimizedContent(),
                    dto.optimizationNotes(),
                    "FULL_AUTO"
                );
            }
            
            return ResumeOptimizationResponse.builder()
                .originalResumeMd(originalMd)
                .optimizedResumeMd(dto.optimizedContent())
                .optimizationNotes(dto.optimizationNotes())
                .optimizationType("FULL_AUTO")
                .build();
                
        } catch (Exception e) {
            log.error("简历优化失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "简历优化失败：" + e.getMessage());
        }
    }

    /**
     * 润色简历的特定部分
     * 
     * @param request 优化请求
     * @return 优化结果
     */
    public ResumeOptimizationResponse polishResume(ResumeOptimizationRequest request) {
        log.info("开始润色简历，润色部分: {}", 
            request.getSections() != null ? String.join(", ", request.getSections()) : "全部");
        
        String resumeText = getResumeText(request);
        String originalMd = convertToMarkdown(resumeText);
        
        try {
            ChatClient chatClient = chatClientBuilder.build();
            BeanOutputConverter<OptimizationResponseDTO> outputConverter = 
                new BeanOutputConverter<>(OptimizationResponseDTO.class);
            
            String systemPrompt = polishResumeSystemPromptTemplate.render();
            Map<String, Object> variables = new HashMap<>();
            variables.put("resumeText", originalMd);
            variables.put("sections", request.getSections() != null ? 
                String.join(", ", request.getSections()) : "全部");
            variables.put("customInstructions", request.getCustomInstructions() != null ? 
                request.getCustomInstructions() : "");
            String userPrompt = userPromptTemplate.render(variables);
            
            String systemPromptWithFormat = systemPrompt + "\n\n" + outputConverter.getFormat();
            
            OptimizationResponseDTO dto = structuredOutputInvoker.invoke(
                chatClient,
                systemPromptWithFormat,
                userPrompt,
                outputConverter,
                ErrorCode.INTERNAL_ERROR,
                "简历润色失败：",
                "简历润色",
                log
            );

            // 如果提供了简历ID，则保存优化结果到数据库
            if (request.getResumeId() != null) {
                persistenceService.saveOptimizationResult(
                    request.getResumeId(),
                    dto.optimizedContent(),
                    dto.optimizationNotes(),
                    "POLISH"
                );
            }
            
            return ResumeOptimizationResponse.builder()
                .originalResumeMd(originalMd)
                .optimizedResumeMd(dto.optimizedContent())
                .optimizationNotes(dto.optimizationNotes())
                .optimizationType("POLISH")
                .build();
                
        } catch (Exception e) {
            log.error("简历润色失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "简历润色失败：" + e.getMessage());
        }
    }

    /**
     * 部分优化简历
     * 
     * @param request 优化请求
     * @return 优化结果
     */
    public ResumeOptimizationResponse partialOptimizeResume(ResumeOptimizationRequest request) {
        log.info("开始部分优化简历，优化部分: {}", 
            request.getSections() != null ? String.join(", ", request.getSections()) : "全部");
        
        if (request.getSections() == null || request.getSections().length == 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "部分优化需要指定要优化的部分");
        }
        
        String resumeText = getResumeText(request);
        String originalMd = convertToMarkdown(resumeText);
        
        try {
            ChatClient chatClient = chatClientBuilder.build();
            BeanOutputConverter<OptimizationResponseDTO> outputConverter = 
                new BeanOutputConverter<>(OptimizationResponseDTO.class);
            
            String systemPrompt = optimizeResumeSystemPromptTemplate.render();
            Map<String, Object> variables = new HashMap<>();
            variables.put("resumeText", originalMd);
            variables.put("sections", String.join(", ", request.getSections()));
            variables.put("customInstructions", request.getCustomInstructions() != null ? 
                request.getCustomInstructions() : "");
            String userPrompt = userPromptTemplate.render(variables);
            
            String systemPromptWithFormat = systemPrompt + "\n\n" + outputConverter.getFormat();
            
            OptimizationResponseDTO dto = structuredOutputInvoker.invoke(
                chatClient,
                systemPromptWithFormat,
                userPrompt,
                outputConverter,
                ErrorCode.INTERNAL_ERROR,
                "简历部分优化失败：",
                "简历部分优化",
                log
            );

            // 如果提供了简历ID，则保存优化结果到数据库
            if (request.getResumeId() != null) {
                persistenceService.saveOptimizationResult(
                    request.getResumeId(),
                    dto.optimizedContent(),
                    dto.optimizationNotes(),
                    "PARTIAL"
                );
            }
            
            return ResumeOptimizationResponse.builder()
                .originalResumeMd(originalMd)
                .optimizedResumeMd(dto.optimizedContent())
                .optimizationNotes(dto.optimizationNotes())
                .optimizationType("PARTIAL")
                .build();
                
        } catch (Exception e) {
            log.error("简历部分优化失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "简历部分优化失败：" + e.getMessage());
        }
    }

    /**
     * 获取简历文本内容
     */
    private String getResumeText(ResumeOptimizationRequest request) {
        if (request.getResumeId() != null) {
            var resumeEntity = resumeRepository.findById(request.getResumeId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "简历不存在"));
            String resumeText = resumeEntity.getResumeText();
            if (resumeText == null || resumeText.isBlank()) {
                resumeText = resumeParseService.downloadAndParseContent(
                    resumeEntity.getStorageKey(),
                    resumeEntity.getOriginalFilename()
                );
            }
            return resumeText;
        } else if (request.getResumeText() != null && !request.getResumeText().isBlank()) {
            return request.getResumeText();
        } else {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "必须提供简历ID或简历文本");
        }
    }
}
