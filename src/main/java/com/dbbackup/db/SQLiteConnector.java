package com.dbbackup.db;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;

/**
 * Connector for SQLite databases using JDBC VACUUM INTO for backups.
 */
public class SQLiteConnector implements DatabaseConnector {
    private static final Logger logger = LoggerFactory.getLogger(SQLiteConnector.class);

    @Override
    public boolean testConnection(ConnectionParams params) throws Exception {
        if (params.getDatabasePath() == null || !Files.exists(Path.of(params.getDatabasePath()))) {
            throw new Exception("SQLite database file does not exist: " + params.getDatabasePath());
        }
        
        String jdbcUrl = "jdbc:sqlite:" + params.getDatabasePath();
        try (Connection conn = DriverManager.getConnection(jdbcUrl)) {
            return conn.isValid(5);
        }
    }

    @Override
    public Path backup(ConnectionParams params, Path outputPath, BackupType backupType, List<String> tables) throws Exception {
        if (backupType != BackupType.FULL) {
            throw new IllegalArgumentException("SQLiteConnector only supports FULL backup");
        }
        if (tables != null && !tables.isEmpty()) {
            logger.warn("SQLite backup does not support table-level backups via VACUUM INTO. Backing up entire database.");
        }

        String jdbcUrl = "jdbc:sqlite:" + params.getDatabasePath();
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             Statement stmt = conn.createStatement()) {
            // VACUUM INTO creates a backup atomically
            stmt.execute("VACUUM INTO '" + outputPath.toString().replace("'", "''") + "'");
        }
        
        return outputPath;
    }

    @Override
    public void restore(ConnectionParams params, Path backupFile, List<String> tables) throws Exception {
        if (params.getDatabasePath() == null || params.getDatabasePath().isBlank()) {
            throw new IllegalArgumentException("SQLite target databasePath is required for restore");
        }
        if (tables != null && !tables.isEmpty()) {
            logger.warn("SQLite restore does not support table-level restores via simple copy. Restoring entire database.");
        }

        // Validate backup file by attempting to open it as a DB
        String jdbcUrl = "jdbc:sqlite:" + backupFile.toString();
        try (Connection conn = DriverManager.getConnection(jdbcUrl)) {
            if (!conn.isValid(5)) {
                throw new Exception("Backup file is not a valid SQLite database");
            }
        }

        Path dbPath = Path.of(params.getDatabasePath());
        Path parent = dbPath.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        Files.copy(backupFile, dbPath, StandardCopyOption.REPLACE_EXISTING);
    }

    @Override
    public List<BackupType> getSupportedBackupTypes() {
        return List.of(BackupType.FULL);
    }

    @Override
    public String getDatabaseTypeName() {
        return "SQLite";
    }

    @Override
    public String getBackupFileExtension() {
        return ".db";
    }
}
