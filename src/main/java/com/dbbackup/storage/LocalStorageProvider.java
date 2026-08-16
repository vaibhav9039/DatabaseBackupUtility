package com.dbbackup.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Local storage implementation of StorageProvider.
 */
public class LocalStorageProvider implements StorageProvider {
    private static final Logger logger = LoggerFactory.getLogger(LocalStorageProvider.class);
    private final Path baseDirectory;

    public LocalStorageProvider(String basePath) {
        this.baseDirectory = Paths.get(basePath);
    }

    @Override
    public void upload(Path localFile, String remotePath) throws IOException {
        Path targetPath = baseDirectory.resolve(remotePath);
        logger.info("Uploading local file {} to {}", localFile, targetPath);
        
        Path parent = targetPath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.copy(localFile, targetPath, StandardCopyOption.REPLACE_EXISTING);
    }

    @Override
    public Path download(String remotePath, Path localDestination) throws IOException {
        Path sourcePath = baseDirectory.resolve(remotePath);
        logger.info("Downloading file {} to {}", sourcePath, localDestination);
        
        Path destParent = localDestination.getParent();
        if (destParent != null) {
            Files.createDirectories(destParent);
        }
        Files.copy(sourcePath, localDestination, StandardCopyOption.REPLACE_EXISTING);
        return localDestination;
    }

    @Override
    public List<String> list(String prefix) throws IOException {
        Path searchPath = baseDirectory.resolve(prefix);
        if (!Files.exists(searchPath)) {
            return List.of();
        }
        
        try (Stream<Path> walk = Files.walk(searchPath)) {
            return walk.filter(Files::isRegularFile)
                       .map(baseDirectory::relativize)
                       .map(Path::toString)
                       .collect(Collectors.toList());
        }
    }

    @Override
    public void delete(String remotePath) throws IOException {
        Path targetPath = baseDirectory.resolve(remotePath);
        logger.info("Deleting file {}", targetPath);
        Files.deleteIfExists(targetPath);
    }

    @Override
    public String getProviderName() {
        return "Local";
    }
}
