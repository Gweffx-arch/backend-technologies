package com.example.catalog.batch;

import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.SkipListener;
import org.springframework.batch.item.file.FlatFileParseException;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class CatalogImportSkipListener implements SkipListener<CatalogCsvRow, Object> {

    @Override
    public void onSkipInRead(Throwable t) {
        if (t instanceof FlatFileParseException parseEx) {
            log.warn("[Batch-Skip][READ] Line #{}: {} | raw='{}'",
                    parseEx.getLineNumber(), parseEx.getMessage(), parseEx.getInput());
        } else {
            log.warn("[Batch-Skip][READ] Skipped malformed line due to: {}", t.getMessage());
        }
    }

    @Override
    public void onSkipInProcess(CatalogCsvRow item, Throwable t) {
        log.warn("[Batch-Skip][PROCESS] Skipped SKU='{}' (title='{}') due to: {}",
                item != null ? item.getSku() : "null",
                item != null ? item.getTitle() : "null",
                t.getMessage());
    }

    @Override
    public void onSkipInWrite(Object item, Throwable t) {
        log.warn("[Batch-Skip][WRITE] Skipped item during write due to: {}", t.getMessage());
    }
}