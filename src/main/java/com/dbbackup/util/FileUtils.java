package com.dbbackup.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * File utility methods for checksum computation, size formatting,
 * temporary file management, and directory operations.
 */
public final class FileUtils {

    private static final int BUFFER_SIZE = 8192;

    private FileUtils() {}

    /**
     * Computes the SHA-256 checksum of a file.
     *
     * @param file the file to checksum
     * @return hex-encoded SHA-256 hash
     * @throws IOException if file cannot be read
     */
    public static String sha256(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream is = Files.newInputStream(file)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int bytesRead;
                while ((bytesRead = is.read(buffer)) != -1) {
                    digest.update(buffer, 0, bytesRead);
                }
            }
            return bytesToHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    /**
     * Formats a byte count into a human-readable string (e.g., "1.5 MB").
     */
    public static String formatBytes(long bytes) {
        if (bytes < 0) return "unknown";
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
    }

    /**
     * Formats a duration in milliseconds to a human-readable string.
     */
    public static String formatDuration(long ms) {
        if (ms < 1000) return ms + "ms";
        long seconds = ms / 1000;
        if (seconds < 60) return seconds + "s";
        long minutes = seconds / 60;
        seconds = seconds % 60;
        if (minutes < 60) return String.format("%dm %ds", minutes, seconds);
        long hours = minutes / 60;
        minutes = minutes % 60;
        return String.format("%dh %dm %ds", hours, minutes, seconds);
    }

    /**
     * Ensures a directory exists, creating it and all parent directories if needed.
     *
     * @param dir the directory path
     * @return the directory path
     * @throws IOException if directory creation fails
     */
    public static Path ensureDirectory(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
        }
        return dir;
    }

    /**
     * Creates a temporary file in the system temp directory with the given prefix and suffix.
     *
     * @param prefix file prefix
     * @param suffix file suffix
     * @return path to the temporary file
     * @throws IOException if file creation fails
     */
    public static Path createTempFile(String prefix, String suffix) throws IOException {
        return Files.createTempFile(prefix, suffix);
    }

    /**
     * Safely deletes a file, ignoring errors if the file doesn't exist.
     */
    public static void deleteQuietly(Path path) {
        try {
            if (path != null && Files.exists(path)) {
                Files.delete(path);
            }
        } catch (IOException ignored) {
            // Intentionally ignored for quiet deletion
        }
    }

    /**
     * Returns the file size in bytes, or -1 if the file doesn't exist.
     */
    public static long fileSize(Path path) {
        try {
            return Files.exists(path) ? Files.size(path) : -1;
        } catch (IOException e) {
            return -1;
        }
    }

    /**
     * Generates a backup filename based on database info and timestamp.
     *
     * @param dbType     database type (mysql, postgresql, etc.)
     * @param dbName     database name
     * @param backupType backup type (full, incremental, etc.)
     * @param extension  file extension
     * @return the generated filename
     */
    public static String generateBackupFileName(String dbType, String dbName,
                                                 String backupType, String extension) {
        String timestamp = java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
        return String.format("%s_%s_%s_%s%s", dbType, dbName, backupType, timestamp, extension);
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder hex = new StringBuilder();
        for (byte b : bytes) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }
}
