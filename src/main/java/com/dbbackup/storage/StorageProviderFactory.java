package com.dbbackup.storage;

import com.dbbackup.config.AppConfig;

/**
 * Factory class for creating StorageProvider instances.
 */
public class StorageProviderFactory {

    /**
     * Creates a StorageProvider based on the configuration.
     *
     * @param config the StorageConfig
     * @return a configured StorageProvider instance
     */
    public static StorageProvider create(AppConfig.StorageConfig config) {
        if (config == null || config.getProvider() == null) {
            throw new IllegalArgumentException("Storage configuration or provider type is missing");
        }

        switch (config.getProvider().toLowerCase()) {
            case "local":
                if (config.getLocal() == null || config.getLocal().getPath() == null) {
                    throw new IllegalArgumentException("Local storage path must be configured");
                }
                return new LocalStorageProvider(config.getLocal().getPath());
            case "s3":
                if (config.getS3() == null) {
                    throw new IllegalArgumentException("S3 configuration must be provided");
                }
                AppConfig.S3Config s3 = config.getS3();
                return new S3StorageProvider(
                        s3.getBucket(),
                        s3.getPrefix(),
                        s3.getRegion(),
                        s3.getAccessKey(),
                        s3.getSecretKey(),
                        s3.getEndpointUrl()
                );
            default:
                throw new IllegalArgumentException("Unknown storage provider: " + config.getProvider());
        }
    }
}
