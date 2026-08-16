package com.dbbackup.db;

import com.dbbackup.util.ProcessRunner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.*;

/**
 * Connector for MySQL databases using mysqldump and mysql CLI tools.
 */
public class MySQLConnector implements DatabaseConnector {
    private static final Logger logger = LoggerFactory.getLogger(MySQLConnector.class);
    private static final int DEFAULT_PORT = 3306;

    public MySQLConnector() {
        if (!ProcessRunner.isAvailable("mysqldump") || !ProcessRunner.isAvailable("mysql")) {
            logger.warn("MySQL CLI tools (mysqldump, mysql) not found in PATH. Backup/restore operations may fail.");
        }
    }

    @Override
    public boolean testConnection(ConnectionParams params) throws Exception {
        int port = params.getPort() > 0 ? params.getPort() : DEFAULT_PORT;
        String jdbcUrl = String.format("jdbc:mysql://%s:%d/%s", params.getHost(), port, params.getDatabase());
        
        Properties props = new Properties();
        if (params.getUsername() != null) props.setProperty("user", params.getUsername());
        if (params.getPassword() != null) props.setProperty("password", params.getPassword());
        if (params.isSsl()) props.setProperty("useSSL", "true");
        
        try (Connection conn = DriverManager.getConnection(jdbcUrl, props)) {
            return conn.isValid(5);
        }
    }

    @Override
    public Path backup(ConnectionParams params, Path outputPath, BackupType backupType, List<String> tables) throws Exception {
        if (backupType != BackupType.FULL && backupType != BackupType.INCREMENTAL) {
            throw new IllegalArgumentException("MySQLConnector does not support " + backupType);
        }

        int port = params.getPort() > 0 ? params.getPort() : DEFAULT_PORT;
        List<String> command = new ArrayList<>(Arrays.asList(
            "mysqldump", "--single-transaction", "--quick", "--routines", "--triggers", "--events",
            "-h", params.getHost(), "-P", String.valueOf(port)
        ));

        if (params.getUsername() != null) {
            command.add("-u");
            command.add(params.getUsername());
        }
        
        command.add(params.getDatabase());
        
        if (tables != null && !tables.isEmpty()) {
            command.addAll(tables);
        }

        Map<String, String> env = new HashMap<>();
        if (params.getPassword() != null) {
            env.put("MYSQL_PWD", params.getPassword());
        }

        ProcessRunner.Result result = ProcessRunner.runWithOutputFile(command, outputPath, env, 120);
        if (!result.isSuccess()) {
            throw new Exception("MySQL backup failed: " + result.getStderr());
        }
        
        return outputPath;
    }

    @Override
    public void restore(ConnectionParams params, Path backupFile, List<String> tables) throws Exception {
        int port = params.getPort() > 0 ? params.getPort() : DEFAULT_PORT;
        List<String> command = new ArrayList<>(Arrays.asList(
            "mysql", "-h", params.getHost(), "-P", String.valueOf(port)
        ));

        if (params.getUsername() != null) {
            command.add("-u");
            command.add(params.getUsername());
        }
        
        command.add(params.getDatabase());

        Map<String, String> env = new HashMap<>();
        if (params.getPassword() != null) {
            env.put("MYSQL_PWD", params.getPassword());
        }

        ProcessRunner.Result result = ProcessRunner.runWithInputFile(command, backupFile, env, 120);
        if (!result.isSuccess()) {
            throw new Exception("MySQL restore failed: " + result.getStderr());
        }
    }

    @Override
    public List<BackupType> getSupportedBackupTypes() {
        return Arrays.asList(BackupType.FULL, BackupType.INCREMENTAL);
    }

    @Override
    public String getDatabaseTypeName() {
        return "MySQL";
    }

    @Override
    public String getBackupFileExtension() {
        return ".sql";
    }
}
