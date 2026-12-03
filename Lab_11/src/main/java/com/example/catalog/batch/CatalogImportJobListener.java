package com.example.catalog.batch;

import com.example.catalog.security.CurrentUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class CatalogImportJobListener implements JobExecutionListener {

    @Override
    public void beforeJob(JobExecution jobExecution) {
        SecurityContextHolder.setContext(SecurityContextHolder.createEmptyContext());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        new CurrentUser("batch:catalogImport", List.of("ROLE_BATCH")),
                        null,
                        List.of()
                )
        );
        log.info("[Batch-Audit] Started job '{}' (executionId={}) as identity 'batch:catalogImport'",
                jobExecution.getJobInstance().getJobName(), jobExecution.getId());
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        log.info("[Batch-Audit] Finished job '{}' (executionId={}) with status={}",
                jobExecution.getJobInstance().getJobName(), jobExecution.getId(), jobExecution.getStatus());
        SecurityContextHolder.clearContext();
    }
}