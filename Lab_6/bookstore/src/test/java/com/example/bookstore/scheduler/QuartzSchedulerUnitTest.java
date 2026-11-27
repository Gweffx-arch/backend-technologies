package com.example.bookstore.scheduler;

import com.example.bookstore.config.QuartzConfig;
import com.example.bookstore.entity.Book;
import com.example.bookstore.repository.BookRepository;
import org.junit.jupiter.api.Test;
import org.quartz.*;
import org.quartz.impl.JobExecutionContextImpl;
import org.quartz.impl.triggers.CronTriggerImpl;
import org.quartz.impl.triggers.SimpleTriggerImpl;
import org.quartz.spi.TriggerFiredBundle;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class QuartzSchedulerUnitTest {

    private final QuartzConfig quartzConfig = new QuartzConfig();

    @Test
    void configuration_definesJobsAndTriggersWithProperKeysNamesAndGroups() {
        JobDetail priceJob = quartzConfig.bookPriceNormalizationJobDetail();
        Trigger dailyTrigger = quartzConfig.dailyPriceNormalizationTrigger(priceJob);
        Trigger weekendTrigger = quartzConfig.weekendPriceNormalizationTrigger(priceJob);

        JobDetail reportJob = quartzConfig.bookCatalogReportJobDetail();
        Trigger reportTrigger = quartzConfig.catalogReportCronTrigger(reportJob);

        assertEquals(QuartzConfig.PRICE_NORMALIZATION_JOB_KEY, priceJob.getKey());
        assertEquals(QuartzConfig.JOB_GROUP, priceJob.getKey().getGroup());
        assertEquals(priceJob.getKey(), dailyTrigger.getJobKey());
        assertEquals(priceJob.getKey(), weekendTrigger.getJobKey());
        assertEquals(QuartzConfig.TRIGGER_GROUP, dailyTrigger.getKey().getGroup());
        assertEquals(QuartzConfig.TRIGGER_GROUP, weekendTrigger.getKey().getGroup());

        assertEquals(QuartzConfig.CATALOG_REPORT_JOB_KEY, reportJob.getKey());
        assertEquals(reportJob.getKey(), reportTrigger.getJobKey());
        assertEquals("catalogReportCronTrigger", reportTrigger.getKey().getName());
    }

    @Test
    void jobDataMap_triggerOverridesJobDefaultsWhileKeepingUnspecifiedKeys() {
        JobDetail priceJob = quartzConfig.bookPriceNormalizationJobDetail();
        Trigger dailyTrigger = quartzConfig.dailyPriceNormalizationTrigger(priceJob);

        JobDataMap merged = new JobDataMap();
        merged.putAll(priceJob.getJobDataMap());
        merged.putAll(dailyTrigger.getJobDataMap());

        assertEquals("100.00", merged.getString(BookPriceNormalizationJob.KEY_MIN_PRICE));
        assertEquals("UAH", merged.getString(BookPriceNormalizationJob.KEY_CURRENCY));
    }

    @Test
    void misfireInstructions_areExplicitlyConfiguredOnAllTriggers() {
        JobDetail priceJob = quartzConfig.bookPriceNormalizationJobDetail();
        CronTrigger dailyCron = (CronTrigger) quartzConfig.dailyPriceNormalizationTrigger(priceJob);
        SimpleTrigger weekendSimple = (SimpleTrigger) quartzConfig.weekendPriceNormalizationTrigger(priceJob);

        JobDetail reportJob = quartzConfig.bookCatalogReportJobDetail();
        CronTrigger reportCron = (CronTrigger) quartzConfig.catalogReportCronTrigger(reportJob);

        assertEquals(CronTrigger.MISFIRE_INSTRUCTION_FIRE_ONCE_NOW, dailyCron.getMisfireInstruction());
        assertEquals(SimpleTrigger.MISFIRE_INSTRUCTION_RESCHEDULE_NEXT_WITH_REMAINING_COUNT, weekendSimple.getMisfireInstruction());
        assertEquals(CronTrigger.MISFIRE_INSTRUCTION_DO_NOTHING, reportCron.getMisfireInstruction());
    }

    @Test
    void cronTriggers_haveExplicitTimeZoneConfigured() {
        JobDetail priceJob = quartzConfig.bookPriceNormalizationJobDetail();
        CronTrigger dailyCron = (CronTrigger) quartzConfig.dailyPriceNormalizationTrigger(priceJob);

        JobDetail reportJob = quartzConfig.bookCatalogReportJobDetail();
        CronTrigger reportCron = (CronTrigger) quartzConfig.catalogReportCronTrigger(reportJob);

        assertEquals(TimeZone.getTimeZone("Europe/Kyiv"), dailyCron.getTimeZone());
        assertEquals("Europe/Kyiv", reportCron.getTimeZone().getID());
    }

    @Test
    void disallowConcurrentExecution_isPresentOnBothJobClasses() {
        assertTrue(BookPriceNormalizationJob.class.isAnnotationPresent(DisallowConcurrentExecution.class));
        assertTrue(BookCatalogReportJob.class.isAnnotationPresent(DisallowConcurrentExecution.class));
    }

    @Test
    void jobExecution_missingOrInvalidParameter_throwsExplicitJobExecutionException() {
        BookMaintenanceService service = mock(BookMaintenanceService.class);
        BookPriceNormalizationJob job = new BookPriceNormalizationJob(service);

        JobDetail jobDetail = JobBuilder.newJob(BookPriceNormalizationJob.class)
                .withIdentity("testJob", "testGroup")
                .usingJobData("wrongKey", "100.00")
                .build();
        SimpleTriggerImpl trigger = new SimpleTriggerImpl();
        trigger.setName("testTrigger");
        trigger.setGroup("testGroup");

        TriggerFiredBundle bundle = new TriggerFiredBundle(
                jobDetail, trigger, null, false, new Date(), new Date(), null, null
        );
        JobExecutionContext context = new JobExecutionContextImpl(mock(Scheduler.class), bundle, job);

        JobExecutionException exception = assertThrows(JobExecutionException.class, () -> job.executeInternal(context));
        assertTrue(exception.getMessage().contains(BookPriceNormalizationJob.KEY_MIN_PRICE));
        verifyNoInteractions(service);
    }

    @Test
    void jobExecution_delegatesSingleCallToServiceWithMergedParameters() throws JobExecutionException {
        BookMaintenanceService service = mock(BookMaintenanceService.class);
        BookPriceNormalizationJob job = new BookPriceNormalizationJob(service);

        JobDetail jobDetail = quartzConfig.bookPriceNormalizationJobDetail();
        CronTriggerImpl trigger = (CronTriggerImpl) quartzConfig.dailyPriceNormalizationTrigger(jobDetail);

        TriggerFiredBundle bundle = new TriggerFiredBundle(
                jobDetail, trigger, null, false, new Date(), new Date(), null, null
        );
        JobExecutionContext context = new JobExecutionContextImpl(mock(Scheduler.class), bundle, job);

        job.executeInternal(context);

        verify(service, times(1)).normalizeBookPrices(new BigDecimal("100.00"), "UAH");
    }

    @Test
    void idempotency_runningNormalizationTwiceProducesNoAdditionalChanges() {
        BookRepository repository = mock(BookRepository.class);
        BookMaintenanceService service = new BookMaintenanceService(repository);

        Book lowPriceBook = Book.builder().id(1L).title("Book 1").author("Author 1").price(new BigDecimal("30.00")).build();
        Book normalPriceBook = Book.builder().id(2L).title("Book 2").author("Author 2").price(new BigDecimal("150.00")).build();

        when(repository.findAll()).thenReturn(List.of(lowPriceBook, normalPriceBook));

        int firstRunUpdates = service.normalizeBookPrices(new BigDecimal("100.00"), "UAH");
        int secondRunUpdates = service.normalizeBookPrices(new BigDecimal("100.00"), "UAH");

        assertEquals(1, firstRunUpdates);
        assertEquals(0, secondRunUpdates);
        assertEquals(new BigDecimal("100.00"), lowPriceBook.getPrice());
        verify(repository, times(1)).save(lowPriceBook);
    }

    @Test
    void errorHandling_reportServiceRetriesUpToMaxRetriesAndStopsWithoutInfiniteLoop() {
        BookRepository repository = mock(BookRepository.class);
        BookMaintenanceService service = new BookMaintenanceService(repository);

        when(repository.findAll()).thenThrow(new RuntimeException("Transient DB error"));

        assertThrows(RuntimeException.class, () -> service.generateCatalogReport("DAILY_SUMMARY", 3));
        verify(repository, times(3)).findAll();
    }
}