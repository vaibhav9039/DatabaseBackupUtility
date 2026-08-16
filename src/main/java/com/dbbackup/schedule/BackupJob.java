package com.dbbackup.schedule;

import java.nio.file.Path;
import java.time.LocalDateTime;

/**
 * Represents a scheduled backup job configuration.
 */
public class BackupJob {
    private String cronExpression;
    private Path configPath;
    private LocalDateTime lastRun;
    private LocalDateTime nextRun;
    private String status;

    public BackupJob() {}

    public BackupJob(String cronExpression, Path configPath) {
        this.cronExpression = cronExpression;
        this.configPath = configPath;
        this.status = "PENDING";
    }

    public String getCronExpression() {
        return cronExpression;
    }

    public void setCronExpression(String cronExpression) {
        this.cronExpression = cronExpression;
    }

    public Path getConfigPath() {
        return configPath;
    }

    public void setConfigPath(Path configPath) {
        this.configPath = configPath;
    }

    public LocalDateTime getLastRun() {
        return lastRun;
    }

    public void setLastRun(LocalDateTime lastRun) {
        this.lastRun = lastRun;
    }

    public LocalDateTime getNextRun() {
        return nextRun;
    }

    public void setNextRun(LocalDateTime nextRun) {
        this.nextRun = nextRun;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    /**
     * Returns a formatted string showing schedule info.
     * @return display string
     */
    public String toDisplayString() {
        return String.format("Job [Cron: %s, Config: %s, Last Run: %s, Next Run: %s, Status: %s]",
                cronExpression,
                configPath != null ? configPath.toString() : "N/A",
                lastRun != null ? lastRun.toString() : "Never",
                nextRun != null ? nextRun.toString() : "Unknown",
                status);
    }
}
