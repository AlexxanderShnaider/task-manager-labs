package com.example.lab11;

import com.example.repository.TaskRepository;
import java.io.File;
import java.util.List;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.launch.support.TaskExecutorJobLauncher;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.file.transform.DelimitedLineTokenizer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class Lab11BatchConfiguration {

    @Bean("lab11JobLauncher")
    public JobLauncher lab11JobLauncher(JobRepository jobRepository) throws Exception {
        TaskExecutorJobLauncher launcher = new TaskExecutorJobLauncher();
        launcher.setJobRepository(jobRepository);
        SimpleAsyncTaskExecutor executor = new SimpleAsyncTaskExecutor("lab11-import-");
        executor.setConcurrencyLimit(2);
        launcher.setTaskExecutor(executor);
        launcher.afterPropertiesSet();
        return launcher;
    }

    @Bean("lab11CsvReader")
    @StepScope
    public FlatFileItemReader<CsvTaskRow> csvReader(
            @Value("#{jobParameters['filePath']}") String filePath) {
        DelimitedLineTokenizer tokenizer = new DelimitedLineTokenizer();
        tokenizer.setNames("externalKey", "title", "description", "completed");
        tokenizer.setStrict(true);
        return new FlatFileItemReaderBuilder<CsvTaskRow>()
                .name("lab11CsvReader")
                .resource(new FileSystemResource(new File(filePath)))
                .linesToSkip(1)
                .lineMapper((line, lineNumber) -> {
                    var fields = tokenizer.tokenize(line);
                    return new CsvTaskRow(lineNumber,
                            fields.readString("externalKey"), fields.readString("title"),
                            fields.readString("description"), fields.readString("completed"));
                })
                .build();
    }

    @Bean("lab11CsvProcessor")
    @StepScope
    public CsvTaskProcessor csvProcessor(TaskRepository repository) {
        return new CsvTaskProcessor(repository);
    }

    @Bean("lab11CsvWriter")
    public ItemWriter<CsvTaskChange> csvWriter(TaskRepository repository) {
        return chunk -> repository.saveAllAndFlush(
                chunk.getItems().stream().map(CsvTaskChange::task).toList());
    }

    @Bean("lab11CsvSkipListener")
    @StepScope
    public Lab11SkipListener csvSkipListener(
            @Value("#{jobParameters['runId']}") Long runId,
            TaskCsvImportSkipRepository repository) {
        return new Lab11SkipListener(runId, repository);
    }

    @Bean("lab11CsvStep")
    public Step csvStep(JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            @Qualifier("lab11CsvReader") FlatFileItemReader<CsvTaskRow> reader,
            @Qualifier("lab11CsvProcessor") CsvTaskProcessor processor,
            @Qualifier("lab11CsvWriter") ItemWriter<CsvTaskChange> writer,
            @Qualifier("lab11CsvSkipListener") Lab11SkipListener skipListener,
            @Value("${app.lab11.chunk-size:3}") int chunkSize,
            @Value("${app.lab11.skip-limit:10}") int skipLimit) {
        return new StepBuilder("lab11CsvStep", jobRepository)
                .<CsvTaskRow, CsvTaskChange>chunk(chunkSize, transactionManager)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .faultTolerant()
                .skip(InvalidCsvTaskRowException.class)
                .skip(org.springframework.batch.item.file.FlatFileParseException.class)
                .skipLimit(skipLimit)
                .listener(skipListener)
                .listener((org.springframework.batch.core.ChunkListener) processor)
                .build();
    }

    @Bean("lab11CsvJob")
    public Job csvJob(JobRepository jobRepository,
            @Qualifier("lab11CsvStep") Step step,
            TaskCsvImportRunRepository repository) {
        return new JobBuilder("lab11CsvJob", jobRepository)
                .listener(new Lab11JobListener(repository))
                .start(step)
                .build();
    }
}
