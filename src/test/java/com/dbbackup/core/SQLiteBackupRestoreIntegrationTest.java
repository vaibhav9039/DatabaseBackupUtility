package com.dbbackup.core;

import com.dbbackup.compress.GzipCompressor;
import com.dbbackup.db.ConnectionParams;
import com.dbbackup.db.SQLiteConnector;
import com.dbbackup.encrypt.AesEncryptor;
import com.dbbackup.logging.BackupLogger;
import com.dbbackup.storage.LocalStorageProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

class SQLiteBackupRestoreIntegrationTest {

    @Test
    void fullEncryptedCompressedBackupAndRestorePipeline(@TempDir Path tempDir) throws Exception {
        Path sourceDb = tempDir.resolve("source.db");
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + sourceDb);
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE users (id INTEGER PRIMARY KEY, name TEXT NOT NULL)");
            stmt.execute("INSERT INTO users (id, name) VALUES (1, 'Alice'), (2, 'Bob')");
        }

        Path backupWorkDir = tempDir.resolve("work");
        Path storageDir = tempDir.resolve("storage");
        String passphrase = "IntegrationTestPassword!99";

        SQLiteConnector connector = new SQLiteConnector();
        GzipCompressor compressor = new GzipCompressor();
        AesEncryptor encryptor = new AesEncryptor();
        LocalStorageProvider storage = new LocalStorageProvider(storageDir.toString());
        BackupLogger backupLogger = new BackupLogger();

        ConnectionParams sourceParams = new ConnectionParams()
                .database("source")
                .databasePath(sourceDb.toString());

        BackupOrchestrator backupOrchestrator = new BackupOrchestrator(
                connector, compressor, encryptor, storage, backupLogger, null, passphrase);

        BackupMetadata metadata = backupOrchestrator.execute(sourceParams, "full", null, backupWorkDir);

        assertEquals("SUCCESS", metadata.getStatus());
        assertTrue(metadata.isEncrypted());
        assertEquals("GZIP", metadata.getCompressionAlgorithm());
        assertEquals("AES-256-GCM", metadata.getEncryptionAlgorithm());
        assertNotNull(metadata.getSha256Checksum());
        assertEquals(64, metadata.getSha256Checksum().length());

        Path storedArtifact = storageDir.resolve(metadata.getStoragePath());
        assertTrue(Files.exists(storedArtifact));
        assertTrue(storedArtifact.toString().endsWith(".db.gz.enc"));

        // Restore into a brand-new SQLite database file
        Path restoredDb = tempDir.resolve("restored.db");
        ConnectionParams restoreParams = new ConnectionParams()
                .database("restored")
                .databasePath(restoredDb.toString());

        RestoreOrchestrator restoreOrchestrator = new RestoreOrchestrator(
                connector, compressor, encryptor, storage, backupLogger, null, passphrase);

        restoreOrchestrator.execute(restoreParams, storedArtifact.toString(), null);

        assertTrue(Files.exists(storedArtifact));
        String encryptedName = storedArtifact.getFileName().toString();
        assertFalse(Files.exists(storageDir.resolve(encryptedName.replace(".enc", ""))));
        assertFalse(Files.exists(storageDir.resolve(encryptedName.replace(".gz.enc", ""))));

        assertTrue(Files.exists(restoredDb));
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + restoredDb);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users")) {
            assertTrue(rs.next());
            assertEquals(2, rs.getInt(1));
        }
    }
}
