package com.dbbackup.cli;

import com.dbbackup.config.AppConfig;
import com.dbbackup.config.ConfigLoader;
import com.dbbackup.schedule.BackupScheduler;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParentCommand;

import java.nio.file.Path;
import java.time.ZonedDateTime;

@Command(name = "schedule", description = "Schedule automated backups")
public class ScheduleCommand implements Runnable {

    @ParentCommand
    private MainCommand parentCommand;

    @Option(names = "--cron", required = true, description = "cron expression like '0 2 * * *'")
    private String cron;

    @Option(names = {"-c", "--config"}, required = true, description = "path to config file")
    private Path configFile;

    @Option(names = "--run-now", description = "execute immediately before starting schedule")
    private boolean runNow;

    @Override
    public void run() {
        try {
            AppConfig config = ConfigLoader.load(configFile);
            
            Runnable backupTask = () -> {
                System.out.println("Running scheduled backup task...");
                // In a complete implementation, this would instantiate BackupOrchestrator
                // and execute it based on the AppConfig provided.
            };

            if (runNow) {
                System.out.println("Executing immediate backup before scheduling...");
                backupTask.run();
            }

            BackupScheduler scheduler = new BackupScheduler(cron, backupTask);
            scheduler.start();
            
            ZonedDateTime nextExecution = scheduler.getNextExecution();
            System.out.println("Scheduler started. Next execution: " + nextExecution);

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("Shutting down scheduler...");
                scheduler.stop();
            }));

            // Keep process alive
            Thread.currentThread().join();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Scheduler interrupted.");
        } catch (Exception e) {
            System.err.println("Error scheduling backups: " + e.getMessage());
            throw new CommandLine.ExecutionException(new CommandLine(this), "Scheduling failed", e);
        }
    }
}
