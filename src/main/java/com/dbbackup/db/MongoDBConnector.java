package com.dbbackup.db;

import com.dbbackup.util.ProcessRunner;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Connector for MongoDB databases using mongodump and mongorestore.
 */
public class MongoDBConnector implements DatabaseConnector {
    private static final Logger logger = LoggerFactory.getLogger(MongoDBConnector.class);
    private static final int DEFAULT_PORT = 27017;

    public MongoDBConnector() {
        if (!ProcessRunner.isAvailable("mongodump") || !ProcessRunner.isAvailable("mongorestore")) {
            logger.warn("MongoDB CLI tools (mongodump, mongorestore) not found in PATH.");
        }
    }

    @Override
    public boolean testConnection(ConnectionParams params) throws Exception {
        int port = params.getPort() > 0 ? params.getPort() : DEFAULT_PORT;
        
        String authString = "";
        if (params.getUsername() != null && params.getPassword() != null) {
            authString = String.format("%s:%s@", params.getUsername(), params.getPassword());
        }
        
        String authDb = params.getAuthSource() != null ? params.getAuthSource() : "admin";
        String options = "?authSource=" + authDb;
        if (params.isSsl()) {
            options += "&tls=true";
        }
        
        String connectionString = String.format("mongodb://%s%s:%d/%s%s", 
                authString, params.getHost(), port, params.getDatabase(), options);
                
        try (MongoClient client = MongoClients.create(connectionString)) {
            Document ping = new Document("ping", 1);
            client.getDatabase(params.getDatabase()).runCommand(ping);
            return true;
        }
    }

    @Override
    public Path backup(ConnectionParams params, Path outputPath, BackupType backupType, List<String> tables) throws Exception {
        if (backupType != BackupType.FULL) {
            throw new IllegalArgumentException("MongoDBConnector only supports FULL backup");
        }

        int port = params.getPort() > 0 ? params.getPort() : DEFAULT_PORT;
        
        List<String> baseCommand = new ArrayList<>(Arrays.asList(
            "mongodump", "--host", params.getHost(), "--port", String.valueOf(port),
            "--db", params.getDatabase(), "--gzip"
        ));

        if (params.getUsername() != null) {
            baseCommand.add("--username");
            baseCommand.add(params.getUsername());
            if (params.getPassword() != null) {
                baseCommand.add("--password");
                baseCommand.add(params.getPassword());
            }
            baseCommand.add("--authenticationDatabase");
            baseCommand.add(params.getAuthSource() != null ? params.getAuthSource() : "admin");
        }

        if (tables != null && !tables.isEmpty()) {
            Files.createDirectories(outputPath);
            baseCommand.add("--out=" + outputPath.toString());
            
            for (String table : tables) {
                List<String> cmd = new ArrayList<>(baseCommand);
                cmd.add("--collection");
                cmd.add(table);
                
                ProcessRunner.Result result = ProcessRunner.run(cmd, null, null, 120);
                if (!result.isSuccess()) {
                    throw new Exception("MongoDB backup failed for collection " + table + ": " + result.getStderr());
                }
            }
        } else {
            baseCommand.add("--archive=" + outputPath.toString());
            ProcessRunner.Result result = ProcessRunner.run(baseCommand, null, null, 120);
            if (!result.isSuccess()) {
                throw new Exception("MongoDB backup failed: " + result.getStderr());
            }
        }
        
        return outputPath;
    }

    @Override
    public void restore(ConnectionParams params, Path backupFile, List<String> tables) throws Exception {
        int port = params.getPort() > 0 ? params.getPort() : DEFAULT_PORT;
        
        List<String> baseCommand = new ArrayList<>(Arrays.asList(
            "mongorestore", "--host", params.getHost(), "--port", String.valueOf(port),
            "--db", params.getDatabase(), "--gzip"
        ));

        if (params.getUsername() != null) {
            baseCommand.add("--username");
            baseCommand.add(params.getUsername());
            if (params.getPassword() != null) {
                baseCommand.add("--password");
                baseCommand.add(params.getPassword());
            }
            baseCommand.add("--authenticationDatabase");
            baseCommand.add(params.getAuthSource() != null ? params.getAuthSource() : "admin");
        }

        if (tables != null && !tables.isEmpty()) {
            for (String table : tables) {
                baseCommand.add("--nsInclude");
                baseCommand.add(params.getDatabase() + "." + table);
            }
        }
        
        if (Files.isDirectory(backupFile)) {
            baseCommand.add(backupFile.toString());
        } else {
            baseCommand.add("--archive=" + backupFile.toString());
        }

        ProcessRunner.Result result = ProcessRunner.run(baseCommand, null, null, 120);
        if (!result.isSuccess()) {
            throw new Exception("MongoDB restore failed: " + result.getStderr());
        }
    }

    @Override
    public List<BackupType> getSupportedBackupTypes() {
        return List.of(BackupType.FULL);
    }

    @Override
    public String getDatabaseTypeName() {
        return "MongoDB";
    }

    @Override
    public String getBackupFileExtension() {
        return ".archive";
    }
}
