package com.example.bookstore.scheduler;

import com.example.bookstore.config.QuartzConfig;
import org.junit.jupiter.api.Test;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.TriggerKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class QuartzPersistenceIntegrationTest {

    @MockitoBean
    private ClientRegistrationRepository clientRegistrationRepository;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Autowired
    private Scheduler scheduler;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void liquibaseCreatesQuartzTablesAndSchedulerPersistsJobsAndTriggers() throws SchedulerException {
        Integer jobDetailsTableCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_NAME = 'QRTZ_JOB_DETAILS'",
                Integer.class
        );
        Integer triggersTableCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_NAME = 'QRTZ_TRIGGERS'",
                Integer.class
        );

        assertEquals(1, jobDetailsTableCount);
        assertEquals(1, triggersTableCount);

        assertTrue(scheduler.checkExists(QuartzConfig.PRICE_NORMALIZATION_JOB_KEY));
        assertTrue(scheduler.checkExists(QuartzConfig.CATALOG_REPORT_JOB_KEY));
        assertTrue(scheduler.checkExists(TriggerKey.triggerKey("dailyPriceNormalizationTrigger", QuartzConfig.TRIGGER_GROUP)));
        assertTrue(scheduler.checkExists(TriggerKey.triggerKey("weekendPriceNormalizationTrigger", QuartzConfig.TRIGGER_GROUP)));
        assertTrue(scheduler.checkExists(TriggerKey.triggerKey("catalogReportCronTrigger", QuartzConfig.TRIGGER_GROUP)));
    }
}