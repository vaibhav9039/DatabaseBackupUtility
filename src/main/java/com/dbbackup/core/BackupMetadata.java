package com.dbbackup.core;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Metadata stored alongside each backup file as a JSON sidecar.
 * Tracks all details needed to identify, verify, and restore a backup.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class BackupMetadata {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .enable(SerializationFeature.INDENT_OUTPUT)
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private String backupId;
    private String databaseType;
    private String databaseName;
    private String host;
    private int port;
    private String backupType;        // FULL, INCREMENTAL, DIFFERENTIAL
    private String backupFileName;
    private long originalSizeBytes;
    private long compressedSizeBytes;
    private boolean encrypted;
    private String compressionAlgorithm;
    private String encryptionAlgorithm;
    private String sha256Checksum;
    private List<String> tables;       // null means all tables
    private String storageProvider;
    private String storagePath;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime startTime;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime endTime;

    private long durationMs;
    private String status;             // SUCCESS, FAILED
    private String errorMessage;

    public BackupMetadata() {}

    // --- Getters and Setters ---

    public String getBackupId() { return backupId; }
    public void setBackupId(String backupId) { this.backupId = backupId; }

    public String getDatabaseType() { return databaseType; }
    public void setDatabaseType(String databaseType) { this.databaseType = databaseType; }

    public String getDatabaseName() { return databaseName; }
    public void setDatabaseName(String databaseName) { this.databaseName = databaseName; }

    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }

    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }

    public String getBackupType() { return backupType; }
    public void setBackupType(String backupType) { this.backupType = backupType; }

    public String getBackupFileName() { return backupFileName; }
    public void setBackupFileName(String backupFileName) { this.backupFileName = backupFileName; }

    public long getOriginalSizeBytes() { return originalSizeBytes; }
    public void setOriginalSizeBytes(long originalSizeBytes) { this.originalSizeBytes = originalSizeBytes; }

    public long getCompressedSizeBytes() { return compressedSizeBytes; }
    public void setCompressedSizeBytes(long compressedSizeBytes) { this.compressedSizeBytes = compressedSizeBytes; }

    public boolean isEncrypted() { return encrypted; }
    public void setEncrypted(boolean encrypted) { this.encrypted = encrypted; }

    public String getCompressionAlgorithm() { return compressionAlgorithm; }
    public void setCompressionAlgorithm(String compressionAlgorithm) { this.compressionAlgorithm = compressionAlgorithm; }

    public String getEncryptionAlgorithm() { return encryptionAlgorithm; }
    public void setEncryptionAlgorithm(String encryptionAlgorithm) { this.encryptionAlgorithm = encryptionAlgorithm; }

    public String getSha256Checksum() { return sha256Checksum; }
    public void setSha256Checksum(String sha256Checksum) { this.sha256Checksum = sha256Checksum; }

    public List<String> getTables() { return tables; }
    public void setTables(List<String> tables) { this.tables = tables; }

    public String getStorageProvider() { return storageProvider; }
    public void setStorageProvider(String storageProvider) { this.storageProvider = storageProvider; }

    public String getStoragePath() { return storagePath; }
    public void setStoragePath(String storagePath) { this.storagePath = storagePath; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

    public long getDurationMs() { return durationMs; }
    public void setDurationMs(long durationMs) { this.durationMs = durationMs; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    // --- Serialization ---

    /**
     * Saves this metadata as a JSON sidecar file next to the backup file.
     */
    public void saveTo(Path path) throws IOException {
        MAPPER.writeValue(path.toFile(), this);
    }

    /**
     * Loads metadata from a JSON sidecar file.
     */
    public static BackupMetadata loadFrom(Path path) throws IOException {
        return MAPPER.readValue(path.toFile(), BackupMetadata.class);
    }

    /**
     * Returns this metadata as a formatted JSON string.
     */
    public String toJson() throws IOException {
        return MAPPER.writeValueAsString(this);
    }

    /**
     * Returns a human-readable summary string.
     */
    public String toSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Backup ID       : %s%n", backupId));
        sb.append(String.format("Database        : %s (%s)%n", databaseName, databaseType));
        sb.append(String.format("Backup Type     : %s%n", backupType));
        sb.append(String.format("File            : %s%n", backupFileName));
        sb.append(String.format("Original Size   : %s%n", formatBytes(originalSizeBytes)));
        if (compressedSizeBytes > 0) {
            sb.append(String.format("Compressed Size : %s (%.1f%% ratio)%n",
                    formatBytes(compressedSizeBytes),
                    (1.0 - (double) compressedSizeBytes / originalSizeBytes) * 100));
        }
        sb.append(String.format("Encrypted       : %s%n", encrypted ? encryptionAlgorithm : "No"));
        sb.append(String.format("Storage         : %s → %s%n", storageProvider, storagePath));
        sb.append(String.format("Started         : %s%n", startTime));
        sb.append(String.format("Duration        : %s%n", formatDuration(durationMs)));
        sb.append(String.format("Status          : %s%n", status));
        if (errorMessage != null) {
            sb.append(String.format("Error           : %s%n", errorMessage));
        }
        return sb.toString();
    }

    private static String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
    }

    private static String formatDuration(long ms) {
        if (ms < 1000) return ms + "ms";
        long seconds = ms / 1000;
        if (seconds < 60) return seconds + "s";
        long minutes = seconds / 60;
        seconds = seconds % 60;
        if (minutes < 60) return String.format("%dm %ds", minutes, seconds);
        long hours = minutes / 60;
        minutes = minutes % 60;
        return String.format("%dh %dm %ds", hours, minutes, seconds);
    }
}
