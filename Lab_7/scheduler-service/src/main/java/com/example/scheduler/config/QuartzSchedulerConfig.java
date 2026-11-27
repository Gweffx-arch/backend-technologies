package com.example.scheduler.config;

import com.example.scheduler.job.CatalogAuditJob;
import org.quartz.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.TimeZone;

@Configuration
public class QuartzSchedulerConfig {

    @Bean
    public JobDetail catalogAuditJobDetail() {
        return JobBuilder.newJob(CatalogAuditJob.class)
                .withIdentity("catalogAuditJob", "scheduler-jobs")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger catalogAuditTrigger(JobDetail catalogAuditJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(catalogAuditJobDetail)
                .withIdentity("catalogAuditTrigger", "scheduler-triggers")
                .withSchedule(CronScheduleBuilder.cronSchedule("0 0 9 * * ?")
                        .inTimeZone(TimeZone.getTimeZone("Europe/Kyiv"))
                        .withMisfireHandlingInstructionDoNothing())
                .build();
    }
}
