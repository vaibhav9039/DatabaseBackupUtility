package com.dbbackup.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.model.*;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

/**
 * AWS S3 implementation of StorageProvider.
 */
public class S3StorageProvider implements StorageProvider {
    private static final Logger logger = LoggerFactory.getLogger(S3StorageProvider.class);
    
    private final S3Client s3Client;
    private final String bucket;
    private final String prefix;

    public S3StorageProvider(String bucket, String prefix, String region, String accessKey, String secretKey, String endpointUrl) {
        this.bucket = bucket;
        this.prefix = prefix != null ? prefix : "";
        
        S3ClientBuilder builder = S3Client.builder();
        
        if (region != null && !region.isEmpty()) {
            builder.region(Region.of(region));
        }
        
        if (accessKey != null && !accessKey.isEmpty() && secretKey != null && !secretKey.isEmpty()) {
            builder.credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)));
        } else {
            builder.credentialsProvider(DefaultCredentialsProvider.create());
        }
        
        if (endpointUrl != null && !endpointUrl.isEmpty()) {
            builder.endpointOverride(URI.create(endpointUrl));
        }
        
        this.s3Client = builder.build();
    }

    private String buildKey(String remotePath) {
        if (prefix.isEmpty()) {
            return remotePath;
        }
        return prefix.endsWith("/") ? prefix + remotePath : prefix + "/" + remotePath;
    }

    @Override
    public void upload(Path localFile, String remotePath) throws IOException {
        String key = buildKey(remotePath);
        logger.info("Uploading local file {} to s3://{}/{}", localFile, bucket, key);
        
        try {
            s3Client.putObject(PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build(), localFile);
            logger.info("Upload complete: s3://{}/{}", bucket, key);
        } catch (S3Exception e) {
            logger.error("Error uploading to S3", e);
            throw new IOException("Failed to upload to S3", e);
        }
    }

    @Override
    public Path download(String remotePath, Path localDestination) throws IOException {
        String key = buildKey(remotePath);
        logger.info("Downloading s3://{}/{} to {}", bucket, key, localDestination);
        
        try {
            s3Client.getObject(GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build(), localDestination);
            logger.info("Download complete: {}", localDestination);
            return localDestination;
        } catch (S3Exception e) {
            logger.error("Error downloading from S3", e);
            throw new IOException("Failed to download from S3", e);
        }
    }

    @Override
    public List<String> list(String searchPrefix) throws IOException {
        String keyPrefix = buildKey(searchPrefix);
        logger.info("Listing objects in s3://{}/{}", bucket, keyPrefix);
        
        try {
            ListObjectsV2Response response = s3Client.listObjectsV2(ListObjectsV2Request.builder()
                    .bucket(bucket)
                    .prefix(keyPrefix)
                    .build());
            
            return response.contents().stream()
                    .map(S3Object::key)
                    .map(key -> prefix.isEmpty() ? key : key.substring(prefix.length() + (prefix.endsWith("/") ? 0 : 1)))
                    .collect(Collectors.toList());
        } catch (S3Exception e) {
            logger.error("Error listing S3 objects", e);
            throw new IOException("Failed to list S3 objects", e);
        }
    }

    @Override
    public void delete(String remotePath) throws IOException {
        String key = buildKey(remotePath);
        logger.info("Deleting object s3://{}/{}", bucket, key);
        
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build());
        } catch (S3Exception e) {
            logger.error("Error deleting from S3", e);
            throw new IOException("Failed to delete from S3", e);
        }
    }

    @Override
    public String getProviderName() {
        return "AWS S3";
    }
}
