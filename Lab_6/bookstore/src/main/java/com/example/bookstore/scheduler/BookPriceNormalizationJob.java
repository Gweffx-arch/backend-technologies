package com.example.bookstore.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.scheduling.quartz.QuartzJobBean;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
@DisallowConcurrentExecution
@RequiredArgsConstructor
public class BookPriceNormalizationJob extends QuartzJobBean {

    public static final String KEY_MIN_PRICE = "minPrice";
    public static final String KEY_CURRENCY = "currency";

    private final BookMaintenanceService maintenanceService;

    @Override
    protected void executeInternal(JobExecutionContext context) throws JobExecutionException {
        JobDataMap mergedMap = context.getMergedJobDataMap();

        if (!mergedMap.containsKey(KEY_MIN_PRICE)) {
            throw new JobExecutionException("Missing required JobDataMap key: " + KEY_MIN_PRICE, false);
        }
        if (!mergedMap.containsKey(KEY_CURRENCY)) {
            throw new JobExecutionException("Missing required JobDataMap key: " + KEY_CURRENCY, false);
        }

        BigDecimal minPrice;
        try {
            Object rawMinPrice = mergedMap.get(KEY_MIN_PRICE);
            minPrice = new BigDecimal(String.valueOf(rawMinPrice));
        } catch (NumberFormatException ex) {
            throw new JobExecutionException("Invalid numeric value for key: " + KEY_MIN_PRICE, ex, false);
        }

        String currency = mergedMap.getString(KEY_CURRENCY);

        try {
            maintenanceService.normalizeBookPrices(minPrice, currency);
        } catch (RuntimeException ex) {
            log.error("BookPriceNormalizationJob failed, waiting for next scheduled trigger", ex);
            throw new JobExecutionException(ex, false);
        }
    }
}