package interview.guide.modules.resume.service;

import interview.guide.common.exception.BusinessException;
import interview.guide.common.exception.ErrorCode;
import interview.guide.infrastructure.export.PdfExportService;
import interview.guide.modules.resume.model.ResumeExportRequest;
import interview.guide.modules.resume.repository.ResumeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 简历导出服务
 * 支持将简历导出为PDF、Markdown、Word等多种格式
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeExportService {

    private final ResumeRepository resumeRepository;
    private final ResumeParseService resumeParseService;
    private final PdfExportService pdfExportService;

    @Value("classpath:fonts/ZhuqueFangsong-Regular.ttf")
    private Resource fontResource;

    /**
     * 导出简历为指定格式
     * 
     * @param request 导出请求
     * @return 导出的字节数组
     */
    public byte[] exportResume(ResumeExportRequest request) {
        log.info("开始导出简历，格式: {}, 简历ID: {}", request.getFormat(), request.getResumeId());

        String resumeText = getResumeText(request);
        String format = request.getFormat().toUpperCase();

        return switch (format) {
            case "PDF" -> exportToPdf(resumeText, request.getFilename());
            case "MD" -> exportToMarkdown(resumeText);
            case "DOC" -> exportToDoc(resumeText, request.getFilename());
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的导出格式：" + format);
        };
    }

    /**
     * 导出为PDF格式
     * 
     * @param resumeText 简历文本
     * @param filename 文件名
     * @return PDF字节数组
     */
    private byte[] exportToPdf(String resumeText, String filename) {
        log.info("导出简历为PDF格式");

        try (PDDocument document = new PDDocument()) {
            PDFont font = PDType0Font.load(document, fontResource.getInputStream());
            
            String[] lines = resumeText.split("\n");
            float leading = 15f;
            float yPosition = 750;
            int currentLineIndex = 0;
            
            while (currentLineIndex < lines.length) {
                PDPage page = new PDPage();
                document.addPage(page);
                
                try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                    contentStream.setFont(font, 12);
                    contentStream.beginText();
                    contentStream.newLineAtOffset(50, yPosition);
                    
                    while (currentLineIndex < lines.length && yPosition >= 50) {
                        String line = lines[currentLineIndex].replaceAll("\\r", "");
                        contentStream.showText(line);
                        contentStream.newLineAtOffset(0, -leading);
                        yPosition -= leading;
                        currentLineIndex++;
                    }
                    
                    contentStream.endText();
                }
                
                // 重置y位置，开始新页面
                yPosition = 750;
            }

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            document.save(outputStream);
            return outputStream.toByteArray();

        } catch (IOException e) {
            log.error("导出PDF失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "导出PDF失败：" + e.getMessage());
        }
    }

    /**
     * 导出为Markdown格式
     * 
     * @param resumeText 简历文本
     * @return Markdown字节数组
     */
    private byte[] exportToMarkdown(String resumeText) {
        log.info("导出简历为Markdown格式");
        return resumeText.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 导出为Word格式（简单实现，实际项目可使用POI等库）
     * 
     * @param resumeText 简历文本
     * @param filename 文件名
     * @return Word字节数组
     */
    private byte[] exportToDoc(String resumeText, String filename) {
        log.info("导出简历为Word格式");

        StringBuilder htmlContent = new StringBuilder();
        htmlContent.append("<html><head><meta charset=\"UTF-8\">");
        htmlContent.append("<title>").append(filename).append("</title>");
        htmlContent.append("</head><body>");

        String[] lines = resumeText.split("\n");
        for (String line : lines) {
            String trimmedLine = line.trim();
            if (trimmedLine.startsWith("# ")) {
                htmlContent.append("<h1>").append(trimmedLine.substring(2)).append("</h1>");
            } else if (trimmedLine.startsWith("## ")) {
                htmlContent.append("<h2>").append(trimmedLine.substring(3)).append("</h2>");
            } else if (trimmedLine.startsWith("### ")) {
                htmlContent.append("<h3>").append(trimmedLine.substring(4)).append("</h3>");
            } else if (trimmedLine.startsWith("- ") || trimmedLine.startsWith("* ")) {
                htmlContent.append("<li>").append(trimmedLine.substring(2)).append("</li>");
            } else if (trimmedLine.isEmpty()) {
                htmlContent.append("<br>");
            } else {
                htmlContent.append("<p>").append(trimmedLine).append("</p>");
            }
        }

        htmlContent.append("</body></html>");

        String wordContent = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
            "<html xmlns:o=\"urn:schemas-microsoft-com:office:office\" " +
            "xmlns:w=\"urn:schemas-microsoft-com:office:word\" " +
            "xmlns=\"http://www.w3.org/TR/REC-html40\">" +
            "<head><meta charset=\"UTF-8\">" +
            "<title>" + filename + "</title>" +
            "<!--[if gte mso 9]><xml><w:WordDocument><w:View>Print</w:View></w:WordDocument></xml><![endif]-->" +
            "</head><body>" + htmlContent + "</body></html>";

        return wordContent.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 获取简历文本内容
     */
    private String getResumeText(ResumeExportRequest request) {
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

    /**
     * 获取导出文件的MIME类型
     * 
     * @param format 格式
     * @return MIME类型
     */
    public String getMimeType(String format) {
        return switch (format.toUpperCase()) {
            case "PDF" -> "application/pdf";
            case "MD" -> "text/markdown";
            case "DOC" -> "application/msword";
            default -> "application/octet-stream";
        };
    }

    /**
     * 获取导出文件的扩展名
     * 
     * @param format 格式
     * @return 文件扩展名
     */
    public String getFileExtension(String format) {
        return switch (format.toUpperCase()) {
            case "PDF" -> ".pdf";
            case "MD" -> ".md";
            case "DOC" -> ".doc";
            default -> ".txt";
        };
    }
}
