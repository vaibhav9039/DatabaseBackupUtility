package com.dbbackup.cli;

import com.dbbackup.compress.CompressionEngine;
import com.dbbackup.compress.GzipCompressor;
import com.dbbackup.compress.ZipCompressor;
import com.dbbackup.config.AppConfig;
import com.dbbackup.config.ConfigLoader;
import com.dbbackup.logging.BackupHistoryManager;
import com.dbbackup.logging.BackupLogger;
import com.dbbackup.core.BackupMetadata;
import com.dbbackup.core.BackupOrchestrator;
import com.dbbackup.db.ConnectionParams;
import com.dbbackup.db.DatabaseConnector;
import com.dbbackup.db.DatabaseConnectorFactory;
import com.dbbackup.encrypt.AesEncryptor;
import com.dbbackup.encrypt.EncryptionEngine;
import com.dbbackup.notify.NotificationService;
import com.dbbackup.notify.SlackNotifier;
import com.dbbackup.storage.LocalStorageProvider;
import com.dbbackup.storage.S3StorageProvider;
import com.dbbackup.storage.StorageProvider;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParentCommand;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

@Command(name = "backup", description = "Perform a database backup")
public class BackupCommand implements Runnable {

    @ParentCommand
    private MainCommand parentCommand;

    @Option(names = "--db-type", required = true, description = "mysql, postgresql, mongodb, sqlite")
    private String dbType;

    @Option(names = "--host", defaultValue = "localhost")
    private String host;

    @Option(names = "--port")
    private Integer port;

    @Option(names = {"-u", "--user"}, description = "Database username")
    private String user;

    @Option(names = {"-p", "--password"}, interactive = true, description = "Database password")
    private String password;

    @Option(names = {"-d", "--database"}, description = "Database name")
    private String database;

    @Option(names = "--db-path", description = "SQLite database file path")
    private String dbPath;

    @Option(names = {"-t", "--type"}, defaultValue = "full", description = "full, incremental, differential")
    private String type;

    @Option(names = "--tables", description = "comma-separated list of tables")
    private String tablesStr;

    @Option(names = "--compress", defaultValue = "gzip", description = "gzip, zip, none")
    private String compress;

    @Option(names = "--encrypt", description = "Enable encryption")
    private boolean encrypt;

    @Option(names = "--encrypt-passphrase", description = "Encryption passphrase")
    private String encryptPassphrase;

    @Option(names = "--storage", defaultValue = "local", description = "local, s3")
    private String storage;

    @Option(names = {"-o", "--output"}, defaultValue = "./backups", description = "Output directory")
    private Path outputDir;

    @Option(names = "--s3-bucket")
    private String s3Bucket;

    @Option(names = "--s3-prefix")
    private String s3Prefix;

    @Option(names = "--s3-region")
    private String s3Region;

    @Option(names = "--notify-slack")
    private String notifySlack;

    @Option(names = {"-c", "--config"}, description = "Path to config file (overrides individual options)")
    private Path configFile;

    @Override
    public void run() {
        try {
            // Config logic (simplified for CLI parsing)
            if (configFile != null || (parentCommand != null && parentCommand.configFile != null)) {
                Path cfgPath = configFile != null ? configFile : parentCommand.configFile;
                AppConfig config = ConfigLoader.load(cfgPath);
                // In a real scenario, merge config with CLI args here
            }

            ConnectionParams params = new ConnectionParams();
            params.setHost(host);
            params.setPort(port != null ? port : 0);
            params.setUsername(user);
            params.setPassword(password);
            params.setDatabase(database);
            params.setDatabasePath(dbPath);

            DatabaseConnector connector = DatabaseConnectorFactory.create(dbType);

            CompressionEngine compEngine = null;
            if ("gzip".equalsIgnoreCase(compress)) {
                compEngine = new GzipCompressor();
            } else if ("zip".equalsIgnoreCase(compress)) {
                compEngine = new ZipCompressor();
            }

            EncryptionEngine encEngine = null;
            if (encrypt) {
                encEngine = new AesEncryptor();
            }

            StorageProvider storageProvider;
            if ("s3".equalsIgnoreCase(storage)) {
                storageProvider = new S3StorageProvider(s3Bucket, s3Prefix, s3Region, null, null, null);
            } else {
                storageProvider = new LocalStorageProvider(outputDir.toString());
            }

            BackupLogger backupLogger = new BackupLogger();
            BackupHistoryManager historyManager = new BackupHistoryManager("dbbackup-history.json");
            
            NotificationService notificationService = null;
            if (notifySlack != null && !notifySlack.isEmpty()) {
                notificationService = new SlackNotifier(notifySlack);
            }

            BackupOrchestrator orchestrator = new BackupOrchestrator(
                    connector, compEngine, encEngine, storageProvider,
                    backupLogger, notificationService, encryptPassphrase
            );

            List<String> tables = (tablesStr != null && !tablesStr.isEmpty()) ? Arrays.asList(tablesStr.split(",")) : null;

            BackupMetadata metadata = orchestrator.execute(params, type, tables, outputDir);
            
            historyManager.addEntry(metadata);
            System.out.println("Backup completed successfully! Backup ID: " + metadata.getBackupId());

        } catch (Exception e) {
            System.err.println("Error during backup: " + e.getMessage());
            throw new CommandLine.ExecutionException(new CommandLine(this), "Backup failed", e);
        }
    }
}
