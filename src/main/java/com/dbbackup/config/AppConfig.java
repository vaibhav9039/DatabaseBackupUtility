package com.dbbackup.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

/**
 * Root configuration POJO mapped from dbbackup.yaml.
 * All fields have sensible defaults so the config file is optional.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AppConfig {

    private DatabaseConfig database = new DatabaseConfig();
    private BackupConfig backup = new BackupConfig();
    private StorageConfig storage = new StorageConfig();
    private CompressionConfig compression = new CompressionConfig();
    private EncryptionConfig encryption = new EncryptionConfig();
    private NotificationConfig notification = new NotificationConfig();
    private ScheduleConfig schedule = new ScheduleConfig();
    private LoggingConfig logging = new LoggingConfig();

    // --- Getters and Setters ---

    public DatabaseConfig getDatabase() { return database; }
    public void setDatabase(DatabaseConfig database) { this.database = database; }

    public BackupConfig getBackup() { return backup; }
    public void setBackup(BackupConfig backup) { this.backup = backup; }

    public StorageConfig getStorage() { return storage; }
    public void setStorage(StorageConfig storage) { this.storage = storage; }

    public CompressionConfig getCompression() { return compression; }
    public void setCompression(CompressionConfig compression) { this.compression = compression; }

    public EncryptionConfig getEncryption() { return encryption; }
    public void setEncryption(EncryptionConfig encryption) { this.encryption = encryption; }

    public NotificationConfig getNotification() { return notification; }
    public void setNotification(NotificationConfig notification) { this.notification = notification; }

    public ScheduleConfig getSchedule() { return schedule; }
    public void setSchedule(ScheduleConfig schedule) { this.schedule = schedule; }

    public LoggingConfig getLogging() { return logging; }
    public void setLogging(LoggingConfig logging) { this.logging = logging; }

    // ====== Nested Config Classes ======

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DatabaseConfig {
        private String type;          // mysql, postgresql, mongodb, sqlite
        private String host = "localhost";
        private int port;
        private String username;
        private String password;
        private String name;          // database name
        private String path;          // for SQLite
        @JsonProperty("auth-source")
        private String authSource;
        private boolean ssl = false;
        @JsonProperty("ssl-cert-path")
        private String sslCertPath;

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getHost() { return host; }
        public void setHost(String host) { this.host = host; }
        public int getPort() { return port; }
        public void setPort(int port) { this.port = port; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getPath() { return path; }
        public void setPath(String path) { this.path = path; }
        public String getAuthSource() { return authSource; }
        public void setAuthSource(String authSource) { this.authSource = authSource; }
        public boolean isSsl() { return ssl; }
        public void setSsl(boolean ssl) { this.ssl = ssl; }
        public String getSslCertPath() { return sslCertPath; }
        public void setSslCertPath(String sslCertPath) { this.sslCertPath = sslCertPath; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class BackupConfig {
        private String type = "full";   // full, incremental, differential
        private List<String> tables;    // null = all
        @JsonProperty("output-dir")
        private String outputDir = "./backups";

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public List<String> getTables() { return tables; }
        public void setTables(List<String> tables) { this.tables = tables; }
        public String getOutputDir() { return outputDir; }
        public void setOutputDir(String outputDir) { this.outputDir = outputDir; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class StorageConfig {
        private String provider = "local";   // local, s3
        private LocalStorageConfig local = new LocalStorageConfig();
        private S3Config s3 = new S3Config();

        public String getProvider() { return provider; }
        public void setProvider(String provider) { this.provider = provider; }
        public LocalStorageConfig getLocal() { return local; }
        public void setLocal(LocalStorageConfig local) { this.local = local; }
        public S3Config getS3() { return s3; }
        public void setS3(S3Config s3) { this.s3 = s3; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class LocalStorageConfig {
        private String path = "./backups";
        @JsonProperty("retention-days")
        private int retentionDays = 30;

        public String getPath() { return path; }
        public void setPath(String path) { this.path = path; }
        public int getRetentionDays() { return retentionDays; }
        public void setRetentionDays(int retentionDays) { this.retentionDays = retentionDays; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class S3Config {
        private String bucket;
        private String prefix = "backups/";
        private String region = "us-east-1";
        @JsonProperty("access-key")
        private String accessKey;
        @JsonProperty("secret-key")
        private String secretKey;
        @JsonProperty("endpoint-url")
        private String endpointUrl;

        public String getBucket() { return bucket; }
        public void setBucket(String bucket) { this.bucket = bucket; }
        public String getPrefix() { return prefix; }
        public void setPrefix(String prefix) { this.prefix = prefix; }
        public String getRegion() { return region; }
        public void setRegion(String region) { this.region = region; }
        public String getAccessKey() { return accessKey; }
        public void setAccessKey(String accessKey) { this.accessKey = accessKey; }
        public String getSecretKey() { return secretKey; }
        public void setSecretKey(String secretKey) { this.secretKey = secretKey; }
        public String getEndpointUrl() { return endpointUrl; }
        public void setEndpointUrl(String endpointUrl) { this.endpointUrl = endpointUrl; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CompressionConfig {
        private boolean enabled = true;
        private String algorithm = "gzip";  // gzip, zip

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getAlgorithm() { return algorithm; }
        public void setAlgorithm(String algorithm) { this.algorithm = algorithm; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class EncryptionConfig {
        private boolean enabled = false;
        private String algorithm = "aes-256-gcm";
        private String passphrase;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getAlgorithm() { return algorithm; }
        public void setAlgorithm(String algorithm) { this.algorithm = algorithm; }
        public String getPassphrase() { return passphrase; }
        public void setPassphrase(String passphrase) { this.passphrase = passphrase; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class NotificationConfig {
        private SlackConfig slack = new SlackConfig();

        public SlackConfig getSlack() { return slack; }
        public void setSlack(SlackConfig slack) { this.slack = slack; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SlackConfig {
        private boolean enabled = false;
        @JsonProperty("webhook-url")
        private String webhookUrl;
        private String channel;
        @JsonProperty("notify-on-success")
        private boolean notifyOnSuccess = true;
        @JsonProperty("notify-on-failure")
        private boolean notifyOnFailure = true;

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getWebhookUrl() { return webhookUrl; }
        public void setWebhookUrl(String webhookUrl) { this.webhookUrl = webhookUrl; }
        public String getChannel() { return channel; }
        public void setChannel(String channel) { this.channel = channel; }
        public boolean isNotifyOnSuccess() { return notifyOnSuccess; }
        public void setNotifyOnSuccess(boolean notifyOnSuccess) { this.notifyOnSuccess = notifyOnSuccess; }
        public boolean isNotifyOnFailure() { return notifyOnFailure; }
        public void setNotifyOnFailure(boolean notifyOnFailure) { this.notifyOnFailure = notifyOnFailure; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ScheduleConfig {
        private String cron;
        private boolean enabled = false;

        public String getCron() { return cron; }
        public void setCron(String cron) { this.cron = cron; }
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class LoggingConfig {
        @JsonProperty("log-dir")
        private String logDir = "logs";
        private String level = "INFO";

        public String getLogDir() { return logDir; }
        public void setLogDir(String logDir) { this.logDir = logDir; }
        public String getLevel() { return level; }
        public void setLevel(String level) { this.level = level; }
    }
}
