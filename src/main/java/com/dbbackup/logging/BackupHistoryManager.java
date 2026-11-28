package com.dbbackup.logging;

import com.dbbackup.core.BackupMetadata;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages backup history in a JSON file.
 */
public class BackupHistoryManager {
    private static final Logger logger = LoggerFactory.getLogger(BackupHistoryManager.class);
    private final Path historyFile;
    private final ObjectMapper objectMapper;

    public BackupHistoryManager(String historyFilePath) {
        this.historyFile = Paths.get(historyFilePath);
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .enable(SerializationFeature.INDENT_OUTPUT)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public void addEntry(BackupMetadata metadata) throws IOException {
        Path parent = historyFile.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }

        try (FileChannel channel = FileChannel.open(historyFile, StandardOpenOption.CREATE, StandardOpenOption.READ, StandardOpenOption.WRITE);
             FileLock lock = channel.lock()) {
            
            List<BackupMetadata> history = readHistoryInternal();
            history.add(metadata);
            
            channel.truncate(0);
            channel.position(0);
            
            byte[] bytes = objectMapper.writeValueAsBytes(history);
            channel.write(java.nio.ByteBuffer.wrap(bytes));
            logger.info("Added entry to backup history for database: {}", metadata.getDatabaseName());
        } catch (IOException e) {
            logger.error("Failed to add entry to backup history", e);
            throw e;
        }
    }

    public List<BackupMetadata> getHistory() throws IOException {
        if (!Files.exists(historyFile)) {
            return new ArrayList<>();
        }
        try (FileChannel channel = FileChannel.open(historyFile, StandardOpenOption.READ);
             FileLock lock = channel.lock(0, Long.MAX_VALUE, true)) {
            return readHistoryInternal();
        }
    }

    public List<BackupMetadata> getHistory(int limit) throws IOException {
        List<BackupMetadata> all = getHistory();
        if (all.size() <= limit) {
            return all;
        }
        return all.subList(all.size() - limit, all.size());
    }

    private List<BackupMetadata> readHistoryInternal() {
        if (!Files.exists(historyFile) || getFileSize(historyFile) == 0) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(historyFile.toFile(), new TypeReference<List<BackupMetadata>>() {});
        } catch (IOException e) {
            logger.error("Failed to read history file. Returning empty history.", e);
            return new ArrayList<>();
        }
    }
    
    private long getFileSize(Path file) {
        try {
            return Files.size(file);
        } catch (IOException e) {
            return 0;
        }
    }
}
