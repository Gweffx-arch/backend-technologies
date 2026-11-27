package com.example.bookstore.config;

import com.example.bookstore.scheduler.BookCatalogReportJob;
import com.example.bookstore.scheduler.BookPriceNormalizationJob;
import org.quartz.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.TimeZone;

@Configuration
public class QuartzConfig {

    public static final String JOB_GROUP = "bookstore-jobs";
    public static final String TRIGGER_GROUP = "bookstore-triggers";

    public static final JobKey PRICE_NORMALIZATION_JOB_KEY =
            JobKey.jobKey("bookPriceNormalizationJob", JOB_GROUP);
    public static final JobKey CATALOG_REPORT_JOB_KEY =
            JobKey.jobKey("bookCatalogReportJob", JOB_GROUP);

    @Bean
    public JobDetail bookPriceNormalizationJobDetail() {
        return JobBuilder.newJob(BookPriceNormalizationJob.class)
                .withIdentity(PRICE_NORMALIZATION_JOB_KEY)
                .withDescription("Normalizes book prices below configured threshold")
                .usingJobData(BookPriceNormalizationJob.KEY_MIN_PRICE, "50.00")
                .usingJobData(BookPriceNormalizationJob.KEY_CURRENCY, "UAH")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger dailyPriceNormalizationTrigger(JobDetail bookPriceNormalizationJobDetail) {
        CronScheduleBuilder scheduleBuilder = CronScheduleBuilder
                .cronSchedule("0 0 2 * * ?")
                .inTimeZone(TimeZone.getTimeZone("Europe/Kyiv"))
                .withMisfireHandlingInstructionFireAndProceed();

        return TriggerBuilder.newTrigger()
                .forJob(bookPriceNormalizationJobDetail)
                .withIdentity("dailyPriceNormalizationTrigger", TRIGGER_GROUP)
                .usingJobData(BookPriceNormalizationJob.KEY_MIN_PRICE, "100.00")
                .withSchedule(scheduleBuilder)
                .build();
    }

    @Bean
    public Trigger weekendPriceNormalizationTrigger(JobDetail bookPriceNormalizationJobDetail) {
        SimpleScheduleBuilder scheduleBuilder = SimpleScheduleBuilder.simpleSchedule()
                .withIntervalInHours(12)
                .repeatForever()
                .withMisfireHandlingInstructionNextWithRemainingCount();

        return TriggerBuilder.newTrigger()
                .forJob(bookPriceNormalizationJobDetail)
                .withIdentity("weekendPriceNormalizationTrigger", TRIGGER_GROUP)
                .usingJobData(BookPriceNormalizationJob.KEY_MIN_PRICE, "75.00")
                .withSchedule(scheduleBuilder)
                .build();
    }

    @Bean
    public JobDetail bookCatalogReportJobDetail() {
        return JobBuilder.newJob(BookCatalogReportJob.class)
                .withIdentity(CATALOG_REPORT_JOB_KEY)
                .withDescription("Generates periodic catalog summary report")
                .usingJobData(BookCatalogReportJob.KEY_REPORT_TYPE, "DAILY_SUMMARY")
                .usingJobData(BookCatalogReportJob.KEY_MAX_RETRIES, 3)
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger catalogReportCronTrigger(JobDetail bookCatalogReportJobDetail) {
        CronScheduleBuilder scheduleBuilder = CronScheduleBuilder
                .cronSchedule("0 30 8 * * ?")
                .inTimeZone(TimeZone.getTimeZone("Europe/Kyiv"))
                .withMisfireHandlingInstructionDoNothing();

        return TriggerBuilder.newTrigger()
                .forJob(bookCatalogReportJobDetail)
                .withIdentity("catalogReportCronTrigger", TRIGGER_GROUP)
                .usingJobData(BookCatalogReportJob.KEY_REPORT_TYPE, "MORNING_AUDIT")
                .withSchedule(scheduleBuilder)
                .build();
    }
}