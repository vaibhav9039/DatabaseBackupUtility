package com.dbbackup.db;

import com.dbbackup.util.ProcessRunner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.*;

/**
 * Connector for PostgreSQL databases using pg_dump and pg_restore.
 */
public class PostgreSQLConnector implements DatabaseConnector {
    private static final Logger logger = LoggerFactory.getLogger(PostgreSQLConnector.class);
    private static final int DEFAULT_PORT = 5432;

    public PostgreSQLConnector() {
        if (!ProcessRunner.isAvailable("pg_dump") || !ProcessRunner.isAvailable("pg_restore")) {
            logger.warn("PostgreSQL CLI tools (pg_dump, pg_restore) not found in PATH.");
        }
    }

    @Override
    public boolean testConnection(ConnectionParams params) throws Exception {
        int port = params.getPort() > 0 ? params.getPort() : DEFAULT_PORT;
        String jdbcUrl = String.format("jdbc:postgresql://%s:%d/%s", params.getHost(), port, params.getDatabase());
        
        Properties props = new Properties();
        if (params.getUsername() != null) props.setProperty("user", params.getUsername());
        if (params.getPassword() != null) props.setProperty("password", params.getPassword());
        if (params.isSsl()) props.setProperty("ssl", "true");
        
        try (Connection conn = DriverManager.getConnection(jdbcUrl, props)) {
            return conn.isValid(5);
        }
    }

    @Override
    public Path backup(ConnectionParams params, Path outputPath, BackupType backupType, List<String> tables) throws Exception {
        if (backupType != BackupType.FULL) {
            throw new IllegalArgumentException("PostgreSQLConnector only supports FULL backup");
        }

        int port = params.getPort() > 0 ? params.getPort() : DEFAULT_PORT;
        List<String> command = new ArrayList<>(Arrays.asList(
            "pg_dump", "-h", params.getHost(), "-p", String.valueOf(port),
            "-F", "c", "-b", "-v", "-f", outputPath.toString()
        ));

        if (params.getUsername() != null) {
            command.add("-U");
            command.add(params.getUsername());
        }
        
        if (tables != null && !tables.isEmpty()) {
            for (String table : tables) {
                command.add("-t");
                command.add(table);
            }
        }
        
        command.add(params.getDatabase());

        Map<String, String> env = new HashMap<>();
        if (params.getPassword() != null) {
            env.put("PGPASSWORD", params.getPassword());
        }

        ProcessRunner.Result result = ProcessRunner.run(command, env, null, 120);
        if (!result.isSuccess()) {
            throw new Exception("PostgreSQL backup failed: " + result.getStderr());
        }
        
        return outputPath;
    }

    @Override
    public void restore(ConnectionParams params, Path backupFile, List<String> tables) throws Exception {
        int port = params.getPort() > 0 ? params.getPort() : DEFAULT_PORT;
        List<String> command = new ArrayList<>(Arrays.asList(
            "pg_restore", "-h", params.getHost(), "-p", String.valueOf(port),
            "-d", params.getDatabase(), "-v"
        ));

        if (params.getUsername() != null) {
            command.add("-U");
            command.add(params.getUsername());
        }
        
        if (tables != null && !tables.isEmpty()) {
            for (String table : tables) {
                command.add("-t");
                command.add(table);
            }
        }
        
        command.add(backupFile.toString());

        Map<String, String> env = new HashMap<>();
        if (params.getPassword() != null) {
            env.put("PGPASSWORD", params.getPassword());
        }

        ProcessRunner.Result result = ProcessRunner.run(command, env, null, 120);
        if (!result.isSuccess()) {
            throw new Exception("PostgreSQL restore failed: " + result.getStderr());
        }
    }

    @Override
    public List<BackupType> getSupportedBackupTypes() {
        return List.of(BackupType.FULL);
    }

    @Override
    public String getDatabaseTypeName() {
        return "PostgreSQL";
    }

    @Override
    public String getBackupFileExtension() {
        return ".dump";
    }
}
