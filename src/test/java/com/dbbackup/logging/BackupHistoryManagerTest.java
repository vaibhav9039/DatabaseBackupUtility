package com.dbbackup.logging;

import com.dbbackup.core.BackupMetadata;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BackupHistoryManagerTest {

    @Test
    void returnsEmptyListWhenHistoryFileDoesNotExist(@TempDir Path tempDir) throws Exception {
        BackupHistoryManager manager = new BackupHistoryManager(tempDir.resolve("missing-history.json").toString());
        assertTrue(manager.getHistory().isEmpty());
        assertTrue(manager.getHistory(5).isEmpty());
    }

    @Test
    void addEntryAndRetrieveWithLimit(@TempDir Path tempDir) throws Exception {
        Path historyPath = tempDir.resolve("nested/dbbackup-history.json");
        BackupHistoryManager manager = new BackupHistoryManager(historyPath.toString());

        for (int i = 1; i <= 3; i++) {
            BackupMetadata meta = new BackupMetadata();
            meta.setBackupId("backup-" + i);
            meta.setDatabaseType("SQLite");
            meta.setDatabaseName("app_" + i);
            meta.setBackupType("full");
            meta.setOriginalSizeBytes(1024L * i);
            meta.setDurationMs(100L * i);
            meta.setStatus("SUCCESS");
            meta.setStartTime(LocalDateTime.now().minusMinutes(5 - i));
            meta.setEndTime(LocalDateTime.now());
            manager.addEntry(meta);
        }

        List<BackupMetadata> all = manager.getHistory();
        assertEquals(3, all.size());
        assertEquals("backup-1", all.get(0).getBackupId());
        assertEquals("backup-3", all.get(2).getBackupId());

        List<BackupMetadata> lastTwo = manager.getHistory(2);
        assertEquals(2, lastTwo.size());
        assertEquals("backup-2", lastTwo.get(0).getBackupId());
        assertEquals("backup-3", lastTwo.get(1).getBackupId());
    }
}
