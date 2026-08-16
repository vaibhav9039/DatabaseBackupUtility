package com.dbbackup.logging;

import com.dbbackup.core.BackupMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Dedicated logger for backup activities.
 */
public class BackupLogger {
    private static final Logger logger = LoggerFactory.getLogger("com.dbbackup.logging.BackupLogger");

    public void logBackupStart(BackupMetadata metadata) {
        logger.info("Starting backup for database: {}, type: {}", metadata.getDatabaseName(), metadata.getDatabaseType());
    }

    public void logSuccess(BackupMetadata metadata) {
        logger.info("Backup complete for database: {}. Duration: {}ms, Size: {} bytes. Summary: {}", 
                metadata.getDatabaseName(), metadata.getDurationMs(), metadata.getOriginalSizeBytes(), metadata.toSummary());
    }

    public void logFailure(BackupMetadata metadata, Exception exception) {
        logger.error("Backup failed for database: {}", metadata.getDatabaseName(), exception);
    }

    public void logRestoreSuccess(String sourcePath) {
        logger.info("Restore complete for source: {}", sourcePath);
    }

    public void logRestoreFailure(String sourcePath, Exception exception) {
        logger.error("Restore failed for source: {}", sourcePath, exception);
    }
}
