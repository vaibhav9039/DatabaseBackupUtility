package com.dbbackup.compress;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * GZIP implementation of CompressionEngine.
 */
public class GzipCompressor implements CompressionEngine {
    private static final Logger logger = LoggerFactory.getLogger(GzipCompressor.class);
    private static final int BUFFER_SIZE = 8192;

    @Override
    public Path compress(Path inputFile) throws IOException {
        Path outputFile = Paths.get(inputFile.toString() + getExtension());
        logger.info("Compressing file {} to {}", inputFile, outputFile);
        
        try (FileInputStream fis = new FileInputStream(inputFile.toFile());
             FileOutputStream fos = new FileOutputStream(outputFile.toFile());
             GZIPOutputStream gzos = new GZIPOutputStream(fos)) {
            
            byte[] buffer = new byte[BUFFER_SIZE];
            int length;
            while ((length = fis.read(buffer)) > 0) {
                gzos.write(buffer, 0, length);
            }
            logger.info("Compression successful: {}", outputFile);
            return outputFile;
        } catch (IOException e) {
            logger.error("Error compressing file {}", inputFile, e);
            Files.deleteIfExists(outputFile);
            throw e;
        }
    }

    @Override
    public Path decompress(Path inputFile) throws IOException {
        String filename = inputFile.getFileName().toString();
        if (!filename.endsWith(getExtension())) {
            throw new IllegalArgumentException("File does not end with " + getExtension());
        }
        
        String outputFilename = filename.substring(0, filename.length() - getExtension().length());
        Path parent = inputFile.getParent();
        Path outputFile = (parent != null ? parent : Paths.get(".")).resolve(outputFilename);
        
        logger.info("Decompressing file {} to {}", inputFile, outputFile);
        
        try (FileInputStream fis = new FileInputStream(inputFile.toFile());
             GZIPInputStream gzis = new GZIPInputStream(fis);
             FileOutputStream fos = new FileOutputStream(outputFile.toFile())) {
            
            byte[] buffer = new byte[BUFFER_SIZE];
            int length;
            while ((length = gzis.read(buffer)) > 0) {
                fos.write(buffer, 0, length);
            }
            logger.info("Decompression successful: {}", outputFile);
            return outputFile;
        } catch (IOException e) {
            logger.error("Error decompressing file {}", inputFile, e);
            Files.deleteIfExists(outputFile);
            throw e;
        }
    }

    @Override
    public String getExtension() {
        return ".gz";
    }

    @Override
    public String getAlgorithmName() {
        return "GZIP";
    }
}
