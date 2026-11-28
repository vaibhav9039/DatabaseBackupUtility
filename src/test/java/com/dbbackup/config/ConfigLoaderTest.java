package com.dbbackup.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConfigLoaderTest {

    @Test
    void loadsYamlAndAppliesDefaultPortAndEnvDefaults(@TempDir Path tempDir) throws Exception {
        String yaml = """
                database:
                  type: postgresql
                  host: ${UNSET_TEST_HOST:db.local}
                  username: ${UNSET_TEST_USER:admin}
                  name: analytics
                backup:
                  type: full
                  output-dir: ./out
                compression:
                  enabled: true
                  algorithm: gzip
                """;
        Path configFile = tempDir.resolve("dbbackup.yaml");
        Files.writeString(configFile, yaml);

        AppConfig config = ConfigLoader.load(configFile);

        assertEquals("postgresql", config.getDatabase().getType());
        assertEquals("db.local", config.getDatabase().getHost());
        assertEquals(5432, config.getDatabase().getPort());
        assertEquals("admin", config.getDatabase().getUsername());
        assertEquals("analytics", config.getDatabase().getName());
        assertTrue(config.getCompression().isEnabled());
        assertEquals("gzip", config.getCompression().getAlgorithm());
    }

    @Test
    void throwsWhenConfigFileMissing(@TempDir Path tempDir) {
        Path missing = tempDir.resolve("does-not-exist.yaml");
        assertThrows(IOException.class, () -> ConfigLoader.load(missing));
    }

    @Test
    void throwsWhenDatabaseSectionNull(@TempDir Path tempDir) throws Exception {
        Path invalid = tempDir.resolve("invalid.yaml");
        Files.writeString(invalid, "database: null\n");

        assertThrows(IllegalArgumentException.class, () -> ConfigLoader.load(invalid));
    }
}
