package interview.guide.infrastructure.export;

import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.font.PdfFontFactory.EmbeddingStrategy;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Text;
import com.itextpdf.layout.properties.TextAlignment;
import interview.guide.common.exception.BusinessException;
import interview.guide.common.exception.ErrorCode;
import interview.guide.modules.resume.model.ResumeEntity;
import interview.guide.modules.resume.model.ResumeOptimizationEntity;
import interview.guide.modules.resume.repository.ResumeOptimizationRepository;
import interview.guide.modules.resume.repository.ResumeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 简历导出服务
 * Resume Export Service
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeExportService {

    private final ResumeRepository resumeRepository;
    private final ResumeOptimizationRepository optimizationRepository;

    private static final DeviceRgb HEADER_COLOR = new DeviceRgb(41, 128, 185);
    private static final DeviceRgb TEXT_COLOR = new DeviceRgb(44, 62, 80);

    /**
     * 导出简历
     *
     * @param resumeId 简历ID
     * @param optimizationId 优化记录ID（可选）
     * @param format 导出格式（pdf, md, doc）
     * @return 导出的字节数组
     */
    public ExportResult export(Long resumeId, Long optimizationId, String format) {
        ResumeEntity resume = resumeRepository.findById(resumeId)
            .orElseThrow(() -> new BusinessException(ErrorCode.RESUME_NOT_FOUND, "简历不存在"));

        String content;
        String filename;

        if (optimizationId != null) {
            ResumeOptimizationEntity optimization = optimizationRepository.findById(optimizationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.OPTIMIZATION_NOT_FOUND, "优化记录不存在"));
            content = optimization.getOptimizedContent();
            filename = resume.getOriginalFilename().replaceFirst("\\.[^.]+$", "") + "_optimized";
        } else {
            content = resume.getResumeText();
            filename = resume.getOriginalFilename().replaceFirst("\\.[^.]+$", "");
        }

        return switch (format.toLowerCase()) {
            case "pdf" -> exportPdf(content, filename);
            case "md" -> exportMarkdown(content, filename);
            case "doc" -> exportDoc(content, filename);
            default -> throw new BusinessException(ErrorCode.UNSUPPORTED_EXPORT_FORMAT, "不支持的导出格式: " + format);
        };
    }

    /**
     * 导出PDF格式
     */
    private ExportResult exportPdf(String content, String filename) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(baos);
        PdfDocument pdfDoc = new PdfDocument(writer);
        Document document = new Document(pdfDoc);

        try {
            PdfFont font = createChineseFont();
            document.setFont(font);

            String[] lines = content.split("\\r?\\n");
            for (String line : lines) {
                String trimmedLine = line.trim();
                if (trimmedLine.isEmpty()) {
                    document.add(new Paragraph("\n"));
                    continue;
                }

                if (trimmedLine.startsWith("## ")) {
                    document.add(new Paragraph(trimmedLine.substring(3))
                        .setFontSize(16)
                        .setBold()
                        .setFontColor(HEADER_COLOR)
                        .setMarginTop(10));
                } else if (trimmedLine.startsWith("# ")) {
                    document.add(new Paragraph(trimmedLine.substring(2))
                        .setFontSize(20)
                        .setBold()
                        .setFontColor(HEADER_COLOR)
                        .setTextAlignment(TextAlignment.CENTER)
                        .setMarginBottom(10));
                } else if (trimmedLine.startsWith("- ") || trimmedLine.startsWith("* ")) {
                    document.add(new Paragraph("• " + trimmedLine.substring(2))
                        .setFontSize(12)
                        .setFontColor(TEXT_COLOR));
                } else {
                    document.add(new Paragraph(trimmedLine)
                        .setFontSize(12)
                        .setFontColor(TEXT_COLOR));
                }
            }

            document.close();
            return new ExportResult(
                baos.toByteArray(),
                filename + ".pdf",
                "application/pdf"
            );
        } catch (Exception e) {
            log.error("导出PDF失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.EXPORT_PDF_FAILED, "导出PDF失败: " + e.getMessage());
        }
    }

    /**
     * 导出Markdown格式
     */
    private ExportResult exportMarkdown(String content, String filename) {
        return new ExportResult(
            content.getBytes(java.nio.charset.StandardCharsets.UTF_8),
            filename + ".md",
            "text/markdown"
        );
    }

    /**
     * 导出DOC格式（简单的文本格式）
     */
    private ExportResult exportDoc(String content, String filename) {
        return new ExportResult(
            content.getBytes(java.nio.charset.StandardCharsets.UTF_8),
            filename + ".doc",
            "application/msword"
        );
    }

    /**
     * 创建支持中文的字体
     */
    private PdfFont createChineseFont() {
        try {
            var fontStream = getClass().getClassLoader().getResourceAsStream("fonts/ZhuqueFangsong-Regular.ttf");
            if (fontStream != null) {
                byte[] fontBytes = fontStream.readAllBytes();
                fontStream.close();
                return PdfFontFactory.createFont(fontBytes, PdfEncodings.IDENTITY_H, EmbeddingStrategy.FORCE_EMBEDDED);
            }
            throw new BusinessException(ErrorCode.EXPORT_PDF_FAILED, "字体文件缺失");
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.EXPORT_PDF_FAILED, "创建字体失败: " + e.getMessage());
        }
    }

    /**
     * 导出结果记录
     */
    public record ExportResult(byte[] content, String filename, String contentType) {
    }
}
