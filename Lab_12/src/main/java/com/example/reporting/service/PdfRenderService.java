package com.example.reporting.service;

import com.example.reporting.exception.ReportGenerationException;
import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import freemarker.template.Configuration;
import freemarker.template.Template;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.StringWriter;
import java.util.Map;

@Service
public class PdfRenderService {

private final Configuration freemarkerConfig;
private final String regularFontPath;
private final String boldFontPath;

public PdfRenderService(
        @Qualifier("reportFreemarkerConfig") Configuration freemarkerConfig,
        @Value("${report.fonts.regular}") String regularFontPath,
        @Value("${report.fonts.bold}") String boldFontPath) {
    this.freemarkerConfig = freemarkerConfig;
    this.regularFontPath = regularFontPath;
    this.boldFontPath = boldFontPath;
}

public byte[] renderPdf(String templateName, Map<String, Object> model) {
    try {
        Template template = freemarkerConfig.getTemplate(templateName);
        StringWriter htmlWriter = new StringWriter();
        template.process(model, htmlWriter);
        String xhtml = htmlWriter.toString();

        try (ByteArrayOutputStream pdfOut = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFont(() -> openFontStream(regularFontPath),
                    "CyrillicDoc", 400, BaseRendererBuilder.FontStyle.NORMAL, true);
            builder.useFont(() -> openFontStream(boldFontPath),
                    "CyrillicDoc", 700, BaseRendererBuilder.FontStyle.NORMAL, true);
            builder.withHtmlContent(xhtml, null);
            builder.toStream(pdfOut);
            builder.run();
            return pdfOut.toByteArray();
        }
    } catch (Exception e) {
        throw new ReportGenerationException(
                "Failed to render PDF report from template '" + templateName + "': " + e.getMessage(), e
        );
    }
}

private InputStream openFontStream(String classpathLocation) {
    try {
        String clean = classpathLocation.startsWith("/") ? classpathLocation.substring(1) : classpathLocation;
        return new ClassPathResource(clean).getInputStream();
    } catch (Exception e) {
        throw new ReportGenerationException("Unable to load font resource: " + classpathLocation, e);
    }
}
}