package com.example.bookstore.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.scheduling.quartz.QuartzJobBean;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@DisallowConcurrentExecution
@RequiredArgsConstructor
public class BookCatalogReportJob extends QuartzJobBean {

    public static final String KEY_REPORT_TYPE = "reportType";
    public static final String KEY_MAX_RETRIES = "maxRetries";
    public static final int DEFAULT_MAX_RETRIES = 3;

    private final BookMaintenanceService maintenanceService;

    @Override
    protected void executeInternal(JobExecutionContext context) throws JobExecutionException {
        JobDataMap mergedMap = context.getMergedJobDataMap();

        if (!mergedMap.containsKey(KEY_REPORT_TYPE)) {
            throw new JobExecutionException("Missing required JobDataMap key: " + KEY_REPORT_TYPE, false);
        }

        String reportType = mergedMap.getString(KEY_REPORT_TYPE);
        int maxRetries = mergedMap.containsKey(KEY_MAX_RETRIES)
                ? mergedMap.getInt(KEY_MAX_RETRIES)
                : DEFAULT_MAX_RETRIES;

        try {
            maintenanceService.generateCatalogReport(reportType, maxRetries);
        } catch (RuntimeException ex) {
            log.error("BookCatalogReportJob failed after {} attempts", maxRetries, ex);
            throw new JobExecutionException(ex, false);
        }
    }
}