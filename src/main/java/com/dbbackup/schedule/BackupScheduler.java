package com.dbbackup.schedule;

import com.cronutils.model.Cron;
import com.cronutils.model.CronType;
import com.cronutils.model.definition.CronDefinitionBuilder;
import com.cronutils.model.time.ExecutionTime;
import com.cronutils.parser.CronParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Cron-based scheduler for backup jobs.
 */
public class BackupScheduler {
    private static final Logger logger = LoggerFactory.getLogger(BackupScheduler.class);

    private final String cronExpression;
    private final Runnable backupTask;
    private ScheduledExecutorService executorService;
    private ExecutionTime executionTime;
    private boolean isRunning = false;

    public BackupScheduler(String cronExpression, Runnable backupTask) {
        this.cronExpression = cronExpression;
        this.backupTask = backupTask;
    }

    /**
     * Starts the scheduler.
     */
    public void start() {
        if (isRunning) {
            logger.warn("Scheduler is already running.");
            return;
        }

        CronParser parser = new CronParser(CronDefinitionBuilder.instanceDefinitionFor(CronType.UNIX));
        Cron cron = parser.parse(cronExpression);
        cron.validate();
        this.executionTime = ExecutionTime.forCron(cron);

        this.executorService = Executors.newSingleThreadScheduledExecutor();
        this.isRunning = true;
        
        scheduleNext();
        logger.info("Scheduler started with cron: {}", cronExpression);
    }

    private void scheduleNext() {
        if (!isRunning) return;

        Optional<ZonedDateTime> nextExecution = executionTime.nextExecution(ZonedDateTime.now());
        if (nextExecution.isPresent()) {
            ZonedDateTime next = nextExecution.get();
            long delay = Duration.between(ZonedDateTime.now(), next).toMillis();
            logger.info("Next backup scheduled at {}", next);
            
            executorService.schedule(() -> {
                try {
                    backupTask.run();
                } catch (Exception e) {
                    logger.error("Scheduled backup failed: {}", e.getMessage(), e);
                } finally {
                    scheduleNext();
                }
            }, delay, TimeUnit.MILLISECONDS);
        } else {
            logger.warn("No future execution time found for cron: {}", cronExpression);
        }
    }

    /**
     * Stops the scheduler.
     */
    public void stop() {
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
            isRunning = false;
            logger.info("Scheduler stopped.");
        }
    }

    /**
     * Gets the next execution time.
     * @return ZonedDateTime of the next run, or null if invalid/not running.
     */
    public ZonedDateTime getNextExecution() {
        if (executionTime != null) {
            return executionTime.nextExecution(ZonedDateTime.now()).orElse(null);
        }
        return null;
    }

    /**
     * Checks if scheduler is running.
     * @return true if running.
     */
    public boolean isRunning() {
        return isRunning;
    }
}
