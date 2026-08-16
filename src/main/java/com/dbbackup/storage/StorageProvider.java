package com.dbbackup.storage;

import java.nio.file.Path;
import java.util.List;

/**
 * Strategy interface for storing and retrieving backup files.
 * Implementations handle local filesystem, AWS S3, etc.
 */
public interface StorageProvider {

    /**
     * Uploads a local file to the configured storage destination.
     *
     * @param localFile  the local file to upload
     * @param remotePath the destination path/key in the storage system
     * @throws Exception if upload fails
     */
    void upload(Path localFile, String remotePath) throws Exception;

    /**
     * Downloads a file from the storage system to a local destination.
     *
     * @param remotePath the source path/key in the storage system
     * @param localDest  the local destination path
     * @return the path to the downloaded file
     * @throws Exception if download fails
     */
    Path download(String remotePath, Path localDest) throws Exception;

    /**
     * Lists files in the storage system matching the given prefix.
     *
     * @param prefix the path prefix to filter by
     * @return list of file paths/keys
     * @throws Exception if listing fails
     */
    List<String> list(String prefix) throws Exception;

    /**
     * Deletes a file from the storage system.
     *
     * @param remotePath the path/key of the file to delete
     * @throws Exception if deletion fails
     */
    void delete(String remotePath) throws Exception;

    /**
     * Returns a human-readable name for this storage provider.
     *
     * @return provider name (e.g., "Local", "AWS S3")
     */
    String getProviderName();
}
