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
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Orchestrates the restore pipeline.
 */
public class RestoreOrchestrator {
    private static final Logger logger = LoggerFactory.getLogger(RestoreOrchestrator.class);

    private final DatabaseConnector connector;
    private final CompressionEngine compressionEngine;
    private final EncryptionEngine encryptionEngine;
    private final StorageProvider storageProvider;
    private final BackupLogger backupLogger;
    private final NotificationService notificationService;
    private final String encryptionPassphrase;

    public RestoreOrchestrator(DatabaseConnector connector,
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
     * Executes the restore pipeline.
     *
     * @param params     Connection parameters
     * @param sourcePath Source path (local or cloud)
     * @param tables     Optional list of tables to restore
     * @throws Exception If restore fails
     */
    public void execute(ConnectionParams params, String sourcePath, List<String> tables) throws Exception {
        logger.info("Starting restore pipeline from source: {}", sourcePath);
        Path workingFile = Paths.get(sourcePath);
        List<Path> tempFilesToClean = new ArrayList<>();

        try {
            // 1. Download if cloud path
            if (sourcePath.startsWith("s3://") || sourcePath.startsWith("gs://") || sourcePath.startsWith("http")) {
                logger.info("Downloading from cloud storage...");
                Path tempDir = FileUtils.createTempFile("restore", "").getParent();
                Path localPath = storageProvider.download(sourcePath, tempDir.resolve("downloaded_backup"));
                tempFilesToClean.add(localPath);
                workingFile = localPath;
            }

            // 2. Decrypt if needed
            if (encryptionEngine != null && workingFile.toString().endsWith(encryptionEngine.getExtension())) {
                logger.info("Decrypting backup...");
                if (encryptionPassphrase == null) {
                    throw new IllegalArgumentException("Encryption passphrase required for encrypted backup");
                }
                Path decryptedFile = encryptionEngine.decrypt(workingFile, encryptionPassphrase);
                tempFilesToClean.add(decryptedFile);
                workingFile = decryptedFile;
            }

            // 3. Decompress if needed
            if (compressionEngine != null && workingFile.toString().endsWith(compressionEngine.getExtension())) {
                logger.info("Decompressing backup...");
                Path decompressedFile = compressionEngine.decompress(workingFile);
                tempFilesToClean.add(decompressedFile);
                workingFile = decompressedFile;
            }

            // 4. Test connection (allow creating new SQLite file on restore)
            boolean isNewSqliteTarget = "SQLite".equalsIgnoreCase(connector.getDatabaseTypeName())
                    && params.getDatabasePath() != null
                    && !Files.exists(Paths.get(params.getDatabasePath()));
            if (!isNewSqliteTarget) {
                logger.info("Testing database connection...");
                connector.testConnection(params);
            }

            // 5. Restore
            logger.info("Restoring database...");
            connector.restore(params, workingFile, tables);

            logger.info("Restore completed successfully.");
            if (backupLogger != null) {
                backupLogger.logRestoreSuccess(sourcePath);
            }
            if (notificationService != null && notificationService.isConfigured()) {
                notificationService.send("Restore Success", "Restore completed successfully for: " + sourcePath, true);
            }

        } catch (Exception e) {
            logger.error("Restore failed: {}", e.getMessage(), e);
            if (backupLogger != null) {
                backupLogger.logRestoreFailure(sourcePath, e);
            }
            if (notificationService != null && notificationService.isConfigured()) {
                notificationService.send("Restore Failed", "Restore failed for " + sourcePath + ": " + e.getMessage(), false);
            }
            throw e;
        } finally {
            // 7. Cleanup intermediate decrypted/decompressed/downloaded temp files
            for (Path tempFile : tempFilesToClean) {
                if (!tempFile.toString().equals(sourcePath)) {
                    FileUtils.deleteQuietly(tempFile);
                }
            }
        }
    }
}
