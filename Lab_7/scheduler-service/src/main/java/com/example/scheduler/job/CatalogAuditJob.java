package com.example.scheduler.job;

import com.example.common.dto.BookDto;
import com.example.scheduler.service.AuditReportService;
import lombok.RequiredArgsConstructor;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.springframework.scheduling.quartz.QuartzJobBean;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@DisallowConcurrentExecution
@RequiredArgsConstructor
public class CatalogAuditJob extends QuartzJobBean {

    private final AuditReportService auditReportService;

    @Override
    protected void executeInternal(JobExecutionContext context) {
        List<BookDto> sample = List.of(new BookDto(1L, "Clean Code", "Robert Martin", BigDecimal.valueOf(500)));
        auditReportService.calculateTotalCatalogValue(sample);
    }
}
