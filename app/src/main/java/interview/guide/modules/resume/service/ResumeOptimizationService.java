package interview.guide.modules.resume.service;

import interview.guide.common.ai.StructuredOutputInvoker;
import interview.guide.common.exception.BusinessException;
import interview.guide.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 简历优化服务
 * 实现简历转MD格式、自动优化和润色功能
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeOptimizationService {

    private final ChatClient chatClient;
    private final StructuredOutputInvoker structuredOutputInvoker;
    private final ResourceLoader resourceLoader;

    /**
     * 将简历文本转换为MD格式
     *
     * @param resumeText 简历文本内容
     * @return MD格式的简历内容
     */
    public String convertToMarkdown(String resumeText) {
        log.info("开始将简历转换为MD格式");
        try {
            String systemPrompt = loadPrompt("resume-convert-system.st");
            String userPrompt = loadPrompt("resume-convert-user.st").replace("{{resume_text}}", resumeText);
            
            return chatClient.prompt()
                .system(systemPrompt)
                .user(userPrompt)
                .call()
                .content();
        } catch (Exception e) {
            log.error("简历转MD格式失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "简历转MD格式失败");
        }
    }

    /**
     * 根据分析结果自动优化简历
     *
     * @param resumeText 原始简历文本
     * @param analysisResult 简历分析结果
     * @return 优化后的简历文本
     */
    public String autoOptimize(String resumeText, String analysisResult) {
        log.info("开始自动优化简历");
        try {
            String systemPrompt = loadPrompt("resume-optimize-system.st");
            String userPrompt = loadPrompt("resume-optimize-user.st")
                .replace("{{resume_text}}", resumeText)
                .replace("{{analysis_result}}", analysisResult);
            
            return chatClient.prompt()
                .system(systemPrompt)
                .user(userPrompt)
                .call()
                .content();
        } catch (Exception e) {
            log.error("简历自动优化失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "简历自动优化失败");
        }
    }

    /**
     * 根据用户选择的内容进行润色
     *
     * @param resumeText 原始简历文本
     * @param sections 要润色的部分
     * @param suggestions 润色建议
     * @return 润色后的简历文本
     */
    public String refineResume(String resumeText, String sections, String suggestions) {
        log.info("开始根据用户选择的内容润色简历");
        try {
            String systemPrompt = loadPrompt("resume-refine-system.st");
            String userPrompt = loadPrompt("resume-refine-user.st")
                .replace("{{resume_text}}", resumeText)
                .replace("{{sections}}", sections)
                .replace("{{suggestions}}", suggestions);
            
            return chatClient.prompt()
                .system(systemPrompt)
                .user(userPrompt)
                .call()
                .content();
        } catch (Exception e) {
            log.error("简历润色失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "简历润色失败");
        }
    }

    /**
     * 加载提示词文件
     *
     * @param filename 提示词文件名
     * @return 提示词内容
     * @throws IOException 读取文件异常
     */
    private String loadPrompt(String filename) throws IOException {
        return resourceLoader.getResource("classpath:prompts/" + filename)
            .getContentAsString(StandardCharsets.UTF_8);
    }
}
