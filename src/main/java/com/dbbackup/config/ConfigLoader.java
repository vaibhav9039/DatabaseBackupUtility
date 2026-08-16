package com.dbbackup.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Loads and validates the application configuration from a YAML file.
 * Supports environment variable substitution using ${VAR_NAME} syntax.
 */
public class ConfigLoader {

    private static final Logger logger = LoggerFactory.getLogger(ConfigLoader.class);
    private static final Pattern ENV_VAR_PATTERN = Pattern.compile("\\$\\{([A-Za-z_][A-Za-z0-9_]*)(?::([^}]*))?}");
    private static final ObjectMapper YAML_MAPPER = new ObjectMapper(new YAMLFactory());

    /**
     * Loads configuration from the given YAML file path.
     * Environment variables in the format ${VAR_NAME} or ${VAR_NAME:default} are resolved.
     *
     * @param configPath path to the YAML config file
     * @return the loaded AppConfig
     * @throws IOException if the file cannot be read or parsed
     */
    public static AppConfig load(Path configPath) throws IOException {
        if (!Files.exists(configPath)) {
            throw new IOException("Configuration file not found: " + configPath.toAbsolutePath());
        }

        logger.info("Loading configuration from: {}", configPath.toAbsolutePath());
        String content = Files.readString(configPath);

        // Substitute environment variables
        String resolved = resolveEnvironmentVariables(content);

        AppConfig config = YAML_MAPPER.readValue(resolved, AppConfig.class);
        validate(config);
        logger.info("Configuration loaded successfully");
        return config;
    }

    /**
     * Returns a default configuration when no config file is specified.
     *
     * @return default AppConfig
     */
    public static AppConfig defaultConfig() {
        return new AppConfig();
    }

    /**
     * Resolves environment variables in the format ${VAR_NAME} or ${VAR_NAME:default_value}.
     */
    static String resolveEnvironmentVariables(String content) {
        Matcher matcher = ENV_VAR_PATTERN.matcher(content);
        StringBuilder result = new StringBuilder();

        while (matcher.find()) {
            String varName = matcher.group(1);
            String defaultValue = matcher.group(2);
            String envValue = System.getenv(varName);

            String replacement;
            if (envValue != null) {
                replacement = envValue;
            } else if (defaultValue != null) {
                replacement = defaultValue;
            } else {
                logger.warn("Environment variable '{}' is not set and has no default", varName);
                replacement = "";
            }

            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    /**
     * Validates that required configuration fields are present.
     */
    private static void validate(AppConfig config) {
        if (config.getDatabase() == null) {
            throw new IllegalArgumentException("Database configuration section is required");
        }

        // Set default ports based on database type
        if (config.getDatabase().getType() != null && config.getDatabase().getPort() == 0) {
            switch (config.getDatabase().getType().toLowerCase()) {
                case "mysql":
                    config.getDatabase().setPort(3306);
                    break;
                case "postgresql":
                case "postgres":
                    config.getDatabase().setPort(5432);
                    break;
                case "mongodb":
                case "mongo":
                    config.getDatabase().setPort(27017);
                    break;
                case "sqlite":
                    // No port needed for SQLite
                    break;
                default:
                    logger.warn("Unknown database type: {}. No default port set.", config.getDatabase().getType());
            }
        }
    }
}
