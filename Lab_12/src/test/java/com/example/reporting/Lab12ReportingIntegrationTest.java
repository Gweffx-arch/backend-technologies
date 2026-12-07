package com.example.reporting;

import com.example.reporting.config.ReportingConfig;
import com.example.reporting.service.OrderReportingService;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.file.Paths;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class Lab12ReportingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void clientInvoicePdf_containsUkrainianText_calculatedTotals_andEmbeddedFonts() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/orders/1001/invoice"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();

        byte[] pdfBytes = result.getResponse().getContentAsByteArray();
        assertEquals("%PDF-", new String(pdfBytes, 0, 5));

        try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
            String text = new PDFTextStripper().getText(doc);
            assertTrue(text.contains("Коваленко Оксана Петрівна"));
            assertTrue(text.contains("Europe/Kyiv"));
            assertTrue(text.contains("2 620,00"));
            assertTrue(text.contains("2 358,00"));
            assertTrue(text.contains("Сторінка 1 з 1"));
        }
    }

    @Test
    void startupFontValidation_failsFastWhenFontMissing() {
        ReportingConfig brokenConfig = new ReportingConfig();
        ReflectionTestUtils.setField(brokenConfig, "regularFontPath", "/reports/fonts/MissingFont.ttf");
        ReflectionTestUtils.setField(brokenConfig, "boldFontPath", "/reports/fonts/CyrillicBold.ttf");

        IllegalStateException ex = assertThrows(IllegalStateException.class, brokenConfig::verifyCyrillicFontsOnStartup);
        assertTrue(ex.getMessage().contains("MissingFont.ttf"));
    }

    @Test
    void adminReportPdf_supportsMultiPageWithHeaders_andRejectsExceedingConfigLimit() throws Exception {
        MvcResult okResult = mockMvc.perform(get("/api/admin/reports/orders").param("limit", "45"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();

        try (PDDocument doc = Loader.loadPDF(okResult.getResponse().getContentAsByteArray())) {
            assertTrue(doc.getNumberOfPages() >= 2, "Expected multi-page admin report for 45 rows");
            String text = new PDFTextStripper().getText(doc);
            assertTrue(text.contains("#1001"));
            assertTrue(text.contains("Сторінка 1 з " + doc.getNumberOfPages()));
            assertTrue(text.contains("Сторінка 2 з " + doc.getNumberOfPages()));
        }

        mockMvc.perform(get("/api/admin/reports/orders").param("limit", "55"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("REPORT_LIMIT_EXCEEDED"));
    }

    @Test
    void templateRenderingError_returnsErrorJsonInsteadOfHalfEmptyPdf() throws Exception {
        mockMvc.perform(get("/api/orders/1001/broken-invoice"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.error").value("REPORT_GENERATION_FAILED"));
    }

    @Test
    void idempotentPdfDocument_persistsAcrossApplicationRestart_andReturnsOriginalFile() {
        String storageDir = Paths.get("generated-reports").toAbsolutePath().toString();

        SpringApplication app1 = new SpringApplication(OrderReportingApplication.class);
        app1.setDefaultProperties(Map.of("server.port", "0", "report.storage-dir", storageDir));

        byte[] firstRunPdf;
        try (ConfigurableApplicationContext ctx1 = app1.run()) {
            OrderReportingService service1 = ctx1.getBean(OrderReportingService.class);
            OrderReportingService.IdempotentPdfResult res1 = service1.getOrCreateIdempotentReceiptPdf(1001L);
            assertFalse(res1.servedFromStorage(), "First request must generate and persist new PDF");
            firstRunPdf = res1.pdfBytes();
        }

        SpringApplication app2 = new SpringApplication(OrderReportingApplication.class);
        app2.setDefaultProperties(Map.of("server.port", "0", "report.storage-dir", storageDir));

        try (ConfigurableApplicationContext ctx2 = app2.run()) {
            OrderReportingService service2 = ctx2.getBean(OrderReportingService.class);
            service2.updateOrderPriceForDemo(1001L, new BigDecimal("9999.00"));

            OrderReportingService.IdempotentPdfResult res2 = service2.getOrCreateIdempotentReceiptPdf(1001L);
            assertTrue(res2.servedFromStorage(), "After restart, persisted PDF must be returned without regeneration");
            assertArrayEquals(firstRunPdf, res2.pdfBytes(), "Returned PDF bytes must match originally issued document");
        }
    }
}