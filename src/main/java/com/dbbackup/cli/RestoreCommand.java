package com.dbbackup.cli;

import com.dbbackup.compress.CompressionEngine;
import com.dbbackup.compress.GzipCompressor;
import com.dbbackup.compress.ZipCompressor;
import com.dbbackup.logging.BackupLogger;
import com.dbbackup.core.RestoreOrchestrator;
import com.dbbackup.db.ConnectionParams;
import com.dbbackup.db.DatabaseConnector;
import com.dbbackup.db.DatabaseConnectorFactory;
import com.dbbackup.encrypt.AesEncryptor;
import com.dbbackup.encrypt.EncryptionEngine;
import com.dbbackup.storage.LocalStorageProvider;
import com.dbbackup.storage.S3StorageProvider;
import com.dbbackup.storage.StorageProvider;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParentCommand;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

@Command(name = "restore", description = "Restore a database from backup")
public class RestoreCommand implements Runnable {

    @ParentCommand
    private MainCommand parentCommand;

    @Option(names = "--db-type", required = true, description = "mysql, postgresql, mongodb, sqlite")
    private String dbType;

    @Option(names = "--host", defaultValue = "localhost")
    private String host;

    @Option(names = "--port")
    private Integer port;

    @Option(names = {"-u", "--user"})
    private String user;

    @Option(names = {"-p", "--password"}, interactive = true)
    private String password;

    @Option(names = {"-d", "--database"})
    private String database;

    @Option(names = "--db-path")
    private String dbPath;

    @Option(names = {"-s", "--source"}, required = true, description = "path to backup file or S3 key")
    private String source;

    @Option(names = "--tables")
    private String tablesStr;

    @Option(names = "--storage", defaultValue = "local")
    private String storage;

    @Option(names = "--s3-bucket")
    private String s3Bucket;

    @Option(names = "--s3-prefix")
    private String s3Prefix;

    @Option(names = "--s3-region")
    private String s3Region;

    @Option(names = "--decrypt", description = "Enable decryption")
    private boolean decrypt;

    @Option(names = "--decrypt-passphrase")
    private String decryptPassphrase;

    @Option(names = {"-c", "--config"})
    private Path configFile;

    @Override
    public void run() {
        try {
            ConnectionParams params = new ConnectionParams();
            params.setHost(host);
            params.setPort(port != null ? port : 0);
            params.setUsername(user);
            params.setPassword(password);
            params.setDatabase(database);
            params.setDatabasePath(dbPath);

            DatabaseConnector connector = DatabaseConnectorFactory.create(dbType);

            // Infer compression from extension if possible, or support multiple
            CompressionEngine compEngine = null;
            if (source.endsWith(".gz")) compEngine = new GzipCompressor();
            else if (source.endsWith(".zip")) compEngine = new ZipCompressor();

            EncryptionEngine encEngine = null;
            if (decrypt || source.endsWith(".enc")) {
                encEngine = new AesEncryptor();
            }

            StorageProvider storageProvider;
            if ("s3".equalsIgnoreCase(storage) || source.startsWith("s3://")) {
                storageProvider = new S3StorageProvider(s3Bucket, s3Prefix, s3Region, null, null, null);
            } else {
                storageProvider = new LocalStorageProvider(".");
            }

            RestoreOrchestrator orchestrator = new RestoreOrchestrator(
                    connector, compEngine, encEngine, storageProvider,
                    new BackupLogger(), null, decryptPassphrase
            );

            List<String> tables = (tablesStr != null && !tablesStr.isEmpty()) ? Arrays.asList(tablesStr.split(",")) : null;

            orchestrator.execute(params, source, tables);
            System.out.println("Restore completed successfully!");

        } catch (Exception e) {
            System.err.println("Error during restore: " + e.getMessage());
            throw new CommandLine.ExecutionException(new CommandLine(this), "Restore failed", e);
        }
    }
}
