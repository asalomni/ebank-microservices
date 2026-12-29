package com.example.relevesservice.batch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.time.ZoneOffset;

@Component
public class StatementLauncher {
    private static final Logger log = LoggerFactory.getLogger(StatementLauncher.class);

    private final JobOperator jobs;
    private final Job statementJob;

    public StatementLauncher(JobOperator jobs, Job statementJob) {
        this.jobs = jobs;
        this.statementJob = statementJob;
    }

    /** Monthly run, for the month that has just ended. */
    @Scheduled(cron = "${statements.cron:0 0 2 1 * *}", zone = "UTC")
    public void runMonthly() {
        run(YearMonth.now(ZoneOffset.UTC).minusMonths(1));
    }

    /** Returns true when every statement was written. One run at a time. */
    public synchronized boolean run(YearMonth month) {
        try {
            // Spring Batch refuses to repeat a finished job with the same parameters: the time makes each run new
            JobExecution execution = jobs.start(statementJob, new JobParametersBuilder()
                    .addString("month", month.toString())
                    .addLong("startedAt", System.currentTimeMillis())
                    .toJobParameters());
            log.info("Statements of {}: {}", month, execution.getStatus());
            return execution.getStatus() == BatchStatus.COMPLETED;
        } catch (Exception e) {
            log.error("Statements of {} could not be generated", month, e);
            return false;
        }
    }
}
