package com.example.catalog.controller;

import com.example.catalog.security.CurrentAuditor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.JobParametersInvalidException;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobExecutionAlreadyRunningException;
import org.springframework.batch.core.repository.JobInstanceAlreadyCompleteException;
import org.springframework.batch.core.repository.JobRestartException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/catalog/import")
@PreAuthorize("hasRole('ADMIN')")
public class CatalogImportController {

    private final JobLauncher asyncJobLauncher;
    private final Job catalogImportJob;
    private final JobExplorer jobExplorer;
    private final Path allowedImportDir;

    public CatalogImportController(
            @Qualifier("asyncJobLauncher") JobLauncher asyncJobLauncher,
            Job catalogImportJob,
            JobExplorer jobExplorer,
            Environment env) {
        this.asyncJobLauncher = asyncJobLauncher;
        this.catalogImportJob = catalogImportJob;
        this.jobExplorer = jobExplorer;
        String baseDir = env.getProperty("catalog.import.base-dir", System.getProperty("java.io.tmpdir") + "/catalog-imports");
        this.allowedImportDir = Paths.get(baseDir).toAbsolutePath().normalize();
    }

    @PostMapping
    public ResponseEntity<?> startImport(
            @RequestParam("fileName") String fileName,
            @RequestParam(name = "rerun", defaultValue = "false") boolean rerun) {

        Path resolvedFile = validateAndResolveSafePath(fileName);
        if (!Files.exists(resolvedFile) || !Files.isRegularFile(resolvedFile)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Import file does not exist: " + fileName);
        }

        JobParametersBuilder paramsBuilder = new JobParametersBuilder()
                .addString("file", resolvedFile.toString(), true)
                .addString("requestedBy", CurrentAuditor.require(), false);

        if (rerun) {
            paramsBuilder.addString("run.id", UUID.randomUUID().toString(), true);
        }

        try {
            JobExecution execution = asyncJobLauncher.run(catalogImportJob, paramsBuilder.toJobParameters());
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("executionId", execution.getId());
            body.put("status", execution.getStatus().name());
            body.put("file", fileName);
            body.put("rerun", rerun);
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(body);
        } catch (JobInstanceAlreadyCompleteException | JobExecutionAlreadyRunningException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "File '" + fileName + "' has already been imported or is currently running. Pass rerun=true to force re-import.",
                    e
            );
        } catch (JobRestartException | JobParametersInvalidException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid batch job parameters: " + e.getMessage(), e);
        }
    }

    @GetMapping("/{executionId}")
    public Map<String, Object> getImportStatus(@PathVariable("executionId") Long executionId) {
        JobExecution execution = jobExplorer.getJobExecution(executionId);
        if (execution == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "JobExecution not found: " + executionId);
        }

        long readCount = 0;
        long writeCount = 0;
        long filterCount = 0;
        long skipCount = 0;

        for (StepExecution step : execution.getStepExecutions()) {
            readCount += step.getReadCount();
            writeCount += step.getWriteCount();
            filterCount += step.getFilterCount();
            skipCount += step.getSkipCount();
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("executionId", execution.getId());
        response.put("status", execution.getStatus().name());
        response.put("exitCode", execution.getExitStatus().getExitCode());
        response.put("read", readCount);
        response.put("write", writeCount);
        response.put("filter", filterCount);
        response.put("skip", skipCount);
        return response;
    }

    private Path validateAndResolveSafePath(String fileName) {
        if (fileName == null || fileName.isBlank()
                || fileName.contains("..")
                || fileName.contains("/")
                || fileName.contains("\\")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid fileName: path traversal is forbidden");
        }
        Path candidate = allowedImportDir.resolve(fileName).normalize();
        if (!candidate.startsWith(allowedImportDir) || !candidate.getParent().equals(allowedImportDir)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Path traversal attempt detected");
        }
        return candidate;
    }
}
