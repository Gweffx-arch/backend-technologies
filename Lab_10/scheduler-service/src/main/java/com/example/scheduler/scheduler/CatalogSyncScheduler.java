package com.example.scheduler.scheduler;

import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
public class CatalogSyncScheduler {

    private final AtomicInteger executionCounter = new AtomicInteger(0);
    private final String instancePort;

    public CatalogSyncScheduler(@Value("${server.port:8082}") String instancePort) {
        this.instancePort = instancePort;
    }

    @Scheduled(fixedDelayString = "${scheduler.audit.fixed-delay-ms:5000}")
    @SchedulerLock(
            name = "CatalogSyncScheduler_syncCatalogAudit",
            lockAtMostFor = "${scheduler.audit.lock-at-most-for:10s}",
            lockAtLeastFor = "${scheduler.audit.lock-at-least-for:3s}"
    )
    public void runCatalogAuditJob() {
        int runNumber = executionCounter.incrementAndGet();
        log.info("[ShedLock-Job] Executing scheduled audit #{} on instance port={} at {}",
                runNumber, instancePort, Instant.now());
    }

    public int getExecutionCount() {
        return executionCounter.get();
    }
}