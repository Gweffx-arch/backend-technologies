package com.example.catalog;

import com.example.catalog.entity.Book;
import com.example.catalog.repository.BookRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class Lab11AuditingAndBatchIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${catalog.import.base-dir}")
    private String importBaseDir;

    @BeforeEach
    void setup() throws Exception {
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("test-cleanup", null, java.util.List.of())
        );
        bookRepository.deleteAll();
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
        Files.createDirectories(Paths.get(importBaseDir));
    }

    @Test
    void auditingWithoutAuthenticatedUser_throwsIllegalStateException() {
        Book unauthenticatedBook = Book.builder()
                .sku("UNAUTH-001")
                .title("Anonymous Attempt")
                .price(new BigDecimal("100.00"))
                .stock(5)
                .build();

        InvalidDataAccessApiUsageException ex = assertThrows(
                InvalidDataAccessApiUsageException.class,
                () -> bookRepository.saveAndFlush(unauthenticatedBook)
        );
        assertTrue(ex.getMostSpecificCause() instanceof IllegalStateException);
    }

    @Test
    void auditFields_enversHistory_notAuditedStock_andAdminAccessControl() throws Exception {
        // 1. Create book as 'editor'
        String createdJson = mockMvc.perform(post("/api/books")
                        .with(httpBasic("editor", "editor123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"BK-101","title":"Domain-Driven Design","price":650.00,"stock":10}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.createdBy").value("editor"))
                .andExpect(jsonPath("$.updatedBy").value("editor"))
                .andReturn().getResponse().getContentAsString();

        Long bookId = objectMapper.readTree(createdJson).get("id").asLong();

        // 2. Update only @NotAudited field 'stock' -> updates updatedBy, but creates NO new Envers revision
        mockMvc.perform(patch("/api/books/" + bookId + "/stock")
                        .with(httpBasic("admin", "admin123"))
                        .param("stock", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedBy").value("admin"))
                .andExpect(jsonPath("$.stock").value(7));

        // 3. Update audited field 'price' -> creates revision #2
        mockMvc.perform(put("/api/books/" + bookId)
                        .with(httpBasic("admin", "admin123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"BK-101","title":"Domain-Driven Design (2nd Ed)","price":720.00,"stock":7}
                                """))
                .andExpect(status().isOk());

        // 4. Non-ADMIN user is forbidden (403) from reading history
        mockMvc.perform(get("/api/admin/books/" + bookId + "/history")
                        .with(httpBasic("editor", "editor123")))
                .andExpect(status().isForbidden());

        // 5. ADMIN reads Envers history -> exactly 2 revisions (ADD by editor, MOD by admin)
        String historyJson = mockMvc.perform(get("/api/admin/books/" + bookId + "/history")
                        .with(httpBasic("admin", "admin123")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode revisions = objectMapper.readTree(historyJson);
        assertEquals(2, revisions.size());
        assertEquals("ADD", revisions.get(0).get("revisionType").asText());
        assertEquals("editor", revisions.get(0).get("changedBy").asText());
        assertEquals("MOD", revisions.get(1).get("revisionType").asText());
        assertEquals("admin", revisions.get(1).get("changedBy").asText());
        assertEquals(720.00, revisions.get(1).get("price").asDouble(), 0.01);
    }

    @Test
    void springBatchCsvImport_handlesCreateUpdateFilterSkip_identity_pathTraversal_andRerun() throws Exception {
        // Prepare CSV #1: 2 valid rows + 1 invalid row (negative price -> skipped)
        String fileName = "catalog_batch_test.csv";
        Path csvPath = Paths.get(importBaseDir).resolve(fileName);
        Files.writeString(csvPath, """
                sku,title,authorName,categoryCode,price,stock
                CSV-001,Clean Code,Robert Martin,ARCH,490.00,12
                CSV-002,Invalid Price Book,Unknown,ARCH,-50.00,5
                CSV-003,Designing Data-Intensive Applications,Martin Kleppmann,DATA,850.00,8
                """);

        // 1. Path traversal protection -> 400 Bad Request
        mockMvc.perform(post("/api/admin/catalog/import")
                        .with(httpBasic("admin", "admin123"))
                        .param("fileName", "../secret.csv"))
                .andExpect(status().isBadRequest());

        // 2. Trigger async import -> 202 Accepted
        String startResp = mockMvc.perform(post("/api/admin/catalog/import")
                        .with(httpBasic("admin", "admin123"))
                        .param("fileName", fileName))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();

        long executionId = objectMapper.readTree(startResp).get("executionId").asLong();

        // Wait until batch job completes
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            String statusJson = mockMvc.perform(get("/api/admin/catalog/import/" + executionId)
                            .with(httpBasic("admin", "admin123")))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();

            JsonNode statusNode = objectMapper.readTree(statusJson);
            assertEquals("COMPLETED", statusNode.get("status").asText());
            assertEquals(3, statusNode.get("read").asInt());
            assertEquals(2, statusNode.get("write").asInt());
            assertEquals(0, statusNode.get("filter").asInt());
            assertEquals(1, statusNode.get("skip").asInt());
        });

        // Verify audit identity is 'batch:catalogImport'
        Book imported = bookRepository.findBySku("CSV-001").orElseThrow();
        assertEquals("batch:catalogImport", imported.getCreatedBy());

        // 3. Duplicate import of same file without rerun=true -> 409 Conflict
        mockMvc.perform(post("/api/admin/catalog/import")
                        .with(httpBasic("admin", "admin123"))
                        .param("fileName", fileName))
                .andExpect(status().isConflict());

        // 4. Modify CSV (CSV-001 unchanged -> filtered, CSV-003 price updated) and rerun=true
        Files.writeString(csvPath, """
                sku,title,authorName,categoryCode,price,stock
                CSV-001,Clean Code,Robert Martin,ARCH,490.00,12
                CSV-003,Designing Data-Intensive Applications,Martin Kleppmann,DATA,890.00,8
                """);

        String rerunResp = mockMvc.perform(post("/api/admin/catalog/import")
                        .with(httpBasic("admin", "admin123"))
                        .param("fileName", fileName)
                        .param("rerun", "true"))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();

        long rerunId = objectMapper.readTree(rerunResp).get("executionId").asLong();

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            String statusJson = mockMvc.perform(get("/api/admin/catalog/import/" + rerunId)
                            .with(httpBasic("admin", "admin123")))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();

            JsonNode statusNode = objectMapper.readTree(statusJson);
            assertEquals("COMPLETED", statusNode.get("status").asText());
            assertEquals(2, statusNode.get("read").asInt());
            assertEquals(1, statusNode.get("write").asInt());
            assertEquals(1, statusNode.get("filter").asInt());
            assertEquals(0, statusNode.get("skip").asInt());
        });
    }
}
