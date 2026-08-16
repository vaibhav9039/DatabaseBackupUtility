package com.dbbackup.db;

import java.nio.file.Path;
import java.util.List;

/**
 * Strategy interface for database-specific backup and restore operations.
 * Each supported DBMS implements this interface with its native tooling.
 */
public interface DatabaseConnector {

    /**
     * Tests connectivity to the database using the provided connection parameters.
     *
     * @param params connection parameters
     * @return true if connection is successful
     * @throws Exception if connection fails with details
     */
    boolean testConnection(ConnectionParams params) throws Exception;

    /**
     * Performs a database backup to the specified output path.
     *
     * @param params     connection parameters
     * @param outputPath path to write the backup file
     * @param backupType type of backup (FULL, INCREMENTAL, DIFFERENTIAL)
     * @param tables     optional list of specific tables/collections to back up (null = all)
     * @return the path to the created backup file
     * @throws Exception if backup fails
     */
    Path backup(ConnectionParams params, Path outputPath, BackupType backupType, List<String> tables) throws Exception;

    /**
     * Restores a database from a backup file.
     *
     * @param params     connection parameters for the target database
     * @param backupFile path to the backup file to restore from
     * @param tables     optional list of specific tables/collections to restore (null = all)
     * @throws Exception if restore fails
     */
    void restore(ConnectionParams params, Path backupFile, List<String> tables) throws Exception;

    /**
     * Returns the list of backup types supported by this connector.
     *
     * @return supported backup types
     */
    List<BackupType> getSupportedBackupTypes();

    /**
     * Returns a human-readable name for this database type.
     *
     * @return database type name (e.g., "MySQL", "PostgreSQL")
     */
    String getDatabaseTypeName();

    /**
     * Returns the file extension for backup files created by this connector.
     *
     * @return file extension (e.g., ".sql", ".dump", ".archive")
     */
    String getBackupFileExtension();

    /**
     * Enum representing the types of backups supported.
     */
    enum BackupType {
        FULL("Full backup of the entire database"),
        INCREMENTAL("Backup of changes since the last backup"),
        DIFFERENTIAL("Backup of changes since the last full backup");

        private final String description;

        BackupType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
