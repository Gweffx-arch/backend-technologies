package com.example.catalog.batch;

import com.example.catalog.entity.Book;
import com.example.catalog.exception.InvalidCatalogRowException;
import com.example.catalog.repository.BookRepository;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.launch.support.TaskExecutorJobLauncher;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.data.RepositoryItemWriter;
import org.springframework.batch.item.data.builder.RepositoryItemWriterBuilder;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.FlatFileParseException;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class CatalogBatchConfig {

    @Bean(name = "asyncJobLauncher")
    public JobLauncher asyncJobLauncher(JobRepository jobRepository) throws Exception {
        TaskExecutorJobLauncher launcher = new TaskExecutorJobLauncher();
        launcher.setJobRepository(jobRepository);
        TaskExecutor executor = new SimpleAsyncTaskExecutor("batch-import-");
        launcher.setTaskExecutor(executor);
        launcher.afterPropertiesSet();
        return launcher;
    }

    @Bean
    @StepScope
    public FlatFileItemReader<CatalogCsvRow> catalogCsvReader(
            @Value("#{jobParameters['file']}") String filePath) {
        return new FlatFileItemReaderBuilder<CatalogCsvRow>()
                .name("catalogCsvReader")
                .resource(new FileSystemResource(filePath))
                .linesToSkip(1)
                .delimited()
                .names("sku", "title", "authorName", "categoryCode", "price", "stock")
                .targetType(CatalogCsvRow.class)
                .build();
    }

    @Bean
    public RepositoryItemWriter<Book> catalogBookWriter(BookRepository bookRepository) {
        return new RepositoryItemWriterBuilder<Book>()
                .repository(bookRepository)
                .methodName("save")
                .build();
    }

    @Bean
    public Step catalogImportStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            FlatFileItemReader<CatalogCsvRow> catalogCsvReader,
            CatalogRowProcessor catalogRowProcessor,
            RepositoryItemWriter<Book> catalogBookWriter,
            CatalogImportSkipListener skipListener,
            @Value("${catalog.import.chunk-size:5}") int chunkSize,
            @Value("${catalog.import.skip-limit:10}") int skipLimit) {
        return new StepBuilder("catalogImportStep", jobRepository)
                .<CatalogCsvRow, Book>chunk(chunkSize, transactionManager)
                .reader(catalogCsvReader)
                .processor(catalogRowProcessor)
                .writer(catalogBookWriter)
                .faultTolerant()
                .skipLimit(skipLimit)
                .skip(FlatFileParseException.class)
                .skip(InvalidCatalogRowException.class)
                .skip(DataIntegrityViolationException.class)
                .listener(skipListener)
                .build();
    }

    @Bean
    public Job catalogImportJob(
            JobRepository jobRepository,
            Step catalogImportStep,
            CatalogImportJobListener jobListener) {
        return new JobBuilder("catalogImportJob", jobRepository)
                .listener(jobListener)
                .start(catalogImportStep)
                .build();
    }
}