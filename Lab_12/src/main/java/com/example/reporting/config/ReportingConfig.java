package com.example.reporting.config;

import freemarker.template.Configuration;
import freemarker.template.TemplateExceptionHandler;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;

import java.util.Locale;

@Slf4j
@org.springframework.context.annotation.Configuration
public class ReportingConfig {

    @Value("${report.fonts.regular}")
    private String regularFontPath;

    @Value("${report.fonts.bold}")
    private String boldFontPath;

    @PostConstruct
    public void verifyCyrillicFontsOnStartup() {
        checkFontResource(regularFontPath, "Regular");
        checkFontResource(boldFontPath, "Bold");
        log.info("[Reporting-Startup] Verified Cyrillic PDF fonts: regular='{}', bold='{}'",
                regularFontPath, boldFontPath);
    }

    private void checkFontResource(String classpathLocation, String weightName) {
        String cleanPath = classpathLocation.startsWith("/") ? classpathLocation.substring(1) : classpathLocation;
        ClassPathResource resource = new ClassPathResource(cleanPath);
        if (!resource.exists() || !resource.isReadable()) {
            throw new IllegalStateException(
                    "Startup check failed: required Cyrillic " + weightName + " font not found at classpath:" + cleanPath
            );
        }
    }

    @Bean(name = "reportFreemarkerConfig")
    public Configuration reportFreemarkerConfig() {
        Configuration cfg = new Configuration(Configuration.VERSION_2_3_33);
        cfg.setClassForTemplateLoading(ReportingConfig.class, "/reports");
        cfg.setDefaultEncoding("UTF-8");
        cfg.setLocale(Locale.forLanguageTag("uk-UA"));
        cfg.setTemplateExceptionHandler(TemplateExceptionHandler.RETHROW_HANDLER);
        cfg.setLogTemplateExceptions(false);
        cfg.setWrapUncheckedExceptions(true);
        return cfg;
    }
}