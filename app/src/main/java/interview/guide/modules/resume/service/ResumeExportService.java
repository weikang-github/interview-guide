package interview.guide.modules.resume.service;

import interview.guide.common.exception.BusinessException;
import interview.guide.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.stereotype.Service;

import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.font.PdfFontFactory.EmbeddingStrategy;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * 简历导出服务
 * 实现多种格式的简历导出功能
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeExportService {

    /**
     * 创建支持中文的字体
     */
    private PdfFont createChineseFont() throws Exception {
        // 使用项目内嵌字体（保证跨平台一致性）
        var fontStream = getClass().getClassLoader().getResourceAsStream("fonts/ZhuqueFangsong-Regular.ttf");
        if (fontStream != null) {
            byte[] fontBytes = fontStream.readAllBytes();
            fontStream.close();
            log.debug("使用项目内嵌字体: fonts/ZhuqueFangsong-Regular.ttf");
            return PdfFontFactory.createFont(fontBytes, "Identity-H", EmbeddingStrategy.FORCE_EMBEDDED);
        }
        
        // 如果字体文件不存在，抛出异常
        log.error("未找到字体文件: fonts/ZhuqueFangsong-Regular.ttf");
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, "字体文件缺失，请联系管理员");
    }

    /**
     * 导出简历为PDF格式
     *
     * @param resumeContent 简历内容
     * @return PDF字节数组
     */
    public byte[] exportToPdf(String resumeContent) {
        log.info("开始导出简历为PDF格式");
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDoc = new PdfDocument(writer);
            Document document = new Document(pdfDoc);
            
            // 使用支持中文的字体
            PdfFont font = createChineseFont();
            document.setFont(font);
            
            // 添加简历内容
            String[] lines = resumeContent.split("\\n");
            for (String line : lines) {
                document.add(new Paragraph(line));
            }
            
            document.close();
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("导出PDF失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "导出PDF失败");
        }
    }

    /**
     * 导出简历为MD格式
     *
     * @param resumeContent 简历内容
     * @return MD字节数组
     */
    public byte[] exportToMarkdown(String resumeContent) {
        log.info("开始导出简历为MD格式");
        try {
            return resumeContent.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("导出MD失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "导出MD失败");
        }
    }

    /**
     * 导出简历为DOC格式
     *
     * @param resumeContent 简历内容
     * @return DOC字节数组
     */
    public byte[] exportToDoc(String resumeContent) {
        log.info("开始导出简历为DOC格式");
        try {
            XWPFDocument document = new XWPFDocument();
            
            // 创建段落
            XWPFParagraph paragraph = document.createParagraph();
            XWPFRun run = paragraph.createRun();
            
            // 设置文本内容
            run.setText(resumeContent);
            run.setFontSize(12);
            
            // 保存到字节数组
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            document.write(baos);
            document.close();
            
            return baos.toByteArray();
        } catch (IOException e) {
            log.error("导出DOC失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "导出DOC失败");
        }
    }

    /**
     * 根据格式导出简历
     *
     * @param resumeContent 简历内容
     * @param format 导出格式 (pdf, md, doc)
     * @return 导出的字节数组
     */
    public byte[] exportResume(String resumeContent, String format) {
        switch (format.toLowerCase()) {
            case "pdf":
                return exportToPdf(resumeContent);
            case "md":
                return exportToMarkdown(resumeContent);
            case "doc":
                return exportToDoc(resumeContent);
            default:
                throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的导出格式: " + format);
        }
    }
}
