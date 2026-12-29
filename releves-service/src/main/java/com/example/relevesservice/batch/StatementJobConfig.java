package com.example.relevesservice.batch;

import com.example.relevesservice.statement.Statement;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class StatementJobConfig {

    @Bean
    Step statementStep(JobRepository jobRepository, PlatformTransactionManager transactionManager,
                       OperationsReader reader, StatementProcessor processor, StatementWriter writer) {
        return new StepBuilder("statementStep", jobRepository)
                .<AccountOperations, Statement>chunk(10)
                .transactionManager(transactionManager)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .build();
    }

    @Bean
    Job statementJob(JobRepository jobRepository, Step statementStep) {
        return new JobBuilder("statementJob", jobRepository).start(statementStep).build();
    }
}
