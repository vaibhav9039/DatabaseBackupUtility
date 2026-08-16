package com.dbbackup.core;

import com.dbbackup.compress.CompressionEngine;
import com.dbbackup.db.ConnectionParams;
import com.dbbackup.db.DatabaseConnector;
import com.dbbackup.encrypt.EncryptionEngine;
import com.dbbackup.logging.BackupLogger;
import com.dbbackup.notify.NotificationService;
import com.dbbackup.storage.StorageProvider;
import com.dbbackup.util.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * Orchestrates the full backup pipeline.
 */
public class BackupOrchestrator {
    private static final Logger logger = LoggerFactory.getLogger(BackupOrchestrator.class);

    private final DatabaseConnector connector;
    private final CompressionEngine compressionEngine;
    private final EncryptionEngine encryptionEngine;
    private final StorageProvider storageProvider;
    private final BackupLogger backupLogger;
    private final NotificationService notificationService;
    private final String encryptionPassphrase;

    public BackupOrchestrator(DatabaseConnector connector,
                              CompressionEngine compressionEngine,
                              EncryptionEngine encryptionEngine,
                              StorageProvider storageProvider,
                              BackupLogger backupLogger,
                              NotificationService notificationService,
                              String encryptionPassphrase) {
        this.connector = connector;
        this.compressionEngine = compressionEngine;
        this.encryptionEngine = encryptionEngine;
        this.storageProvider = storageProvider;
        this.backupLogger = backupLogger;
        this.notificationService = notificationService;
        this.encryptionPassphrase = encryptionPassphrase;
    }

    /**
     * Executes the backup process.
     *
     * @param params    Database connection parameters
     * @param backupType The type of backup (FULL, INCREMENTAL, DIFFERENTIAL)
     * @param tables    List of tables to backup (or null for all)
     * @param outputDir Directory to store local backup files
     * @return BackupMetadata containing information about the backup
     * @throws Exception If any step of the backup pipeline fails
     */
    public BackupMetadata execute(ConnectionParams params, String backupType, List<String> tables, Path outputDir) throws Exception {
        BackupMetadata metadata = new BackupMetadata();
        metadata.setBackupId(UUID.randomUUID().toString());
        metadata.setStartTime(LocalDateTime.now());
        metadata.setDatabaseType(connector.getDatabaseTypeName());
        metadata.setDatabaseName(params.getDatabase());
        metadata.setBackupType(backupType);

        try {
            logger.info("Starting backup pipeline for {}", metadata.getBackupId());
            FileUtils.ensureDirectory(outputDir);
            
            // 2. Test connection
            connector.testConnection(params);
            
            // 3. Generate filename
            String filename = FileUtils.generateBackupFileName(metadata.getDatabaseType(), params.getDatabase(), backupType, connector.getBackupFileExtension());
            Path backupFile = outputDir.resolve(filename);
            metadata.setBackupFileName(filename);
            
            // 4. Create backup
            logger.info("Executing database backup to {}", backupFile);
            connector.backup(params, backupFile, DatabaseConnector.BackupType.valueOf(backupType.toUpperCase()), tables);
            
            // 5. Record original size
            long originalSize = FileUtils.fileSize(backupFile);
            metadata.setOriginalSizeBytes(originalSize);
            Path currentFile = backupFile;
            
            // 6. Compress if enabled
            if (compressionEngine != null) {
                logger.info("Compressing backup using {}", compressionEngine.getAlgorithmName());
                Path compressedFile = compressionEngine.compress(currentFile);
                metadata.setCompressedSizeBytes(FileUtils.fileSize(compressedFile));
                metadata.setCompressionAlgorithm(compressionEngine.getAlgorithmName());
                FileUtils.deleteQuietly(currentFile);
                currentFile = compressedFile;
            }
            
            // 7. Encrypt if enabled
            if (encryptionEngine != null && encryptionPassphrase != null) {
                logger.info("Encrypting backup using {}", encryptionEngine.getAlgorithmName());
                Path encryptedFile = encryptionEngine.encrypt(currentFile, encryptionPassphrase);
                metadata.setEncryptionAlgorithm(encryptionEngine.getAlgorithmName());
                metadata.setEncrypted(true);
                FileUtils.deleteQuietly(currentFile);
                currentFile = encryptedFile;
            }
            
            // 8. Compute SHA-256
            String checksum = FileUtils.sha256(currentFile);
            metadata.setSha256Checksum(checksum);
            
            // 9. Upload
            logger.info("Uploading to storage via {}", storageProvider.getProviderName());
            String remotePath = currentFile.getFileName().toString();
            storageProvider.upload(currentFile, remotePath);
            metadata.setStoragePath(remotePath);
            metadata.setStorageProvider(storageProvider.getProviderName());
            
            // 10. Save metadata sidecar
            Path metadataFile = outputDir.resolve(metadata.getBackupId() + "_meta.json");
            metadata.saveTo(metadataFile);
            storageProvider.upload(metadataFile, metadataFile.getFileName().toString());
            
            // 11. Set end time and status
            metadata.setEndTime(LocalDateTime.now());
            metadata.setDurationMs(Duration.between(metadata.getStartTime(), metadata.getEndTime()).toMillis());
            metadata.setStatus("SUCCESS");
            
            // 12. Log completion
            if (backupLogger != null) {
                backupLogger.logSuccess(metadata);
            }
            
            // 13. Notify
            if (notificationService != null && notificationService.isConfigured()) {
                notificationService.send("Backup Success", "Backup completed: " + metadata.toSummary(), true);
            }
            
            logger.info("Backup completed successfully in {} ms", metadata.getDurationMs());
            return metadata;
            
        } catch (Exception e) {
            metadata.setEndTime(LocalDateTime.now());
            metadata.setStatus("FAILED");
            metadata.setErrorMessage(e.getMessage());
            
            logger.error("Backup failed: {}", e.getMessage(), e);
            if (backupLogger != null) {
                backupLogger.logFailure(metadata, e);
            }
            if (notificationService != null && notificationService.isConfigured()) {
                notificationService.send("Backup Failed", "Error: " + e.getMessage(), false);
            }
            throw e;
        }
    }
}
