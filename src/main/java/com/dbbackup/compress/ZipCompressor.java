package com.dbbackup.compress;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * ZIP implementation of CompressionEngine.
 */
public class ZipCompressor implements CompressionEngine {
    private static final Logger logger = LoggerFactory.getLogger(ZipCompressor.class);
    private static final int BUFFER_SIZE = 8192;

    @Override
    public Path compress(Path inputFile) throws IOException {
        Path outputFile = Paths.get(inputFile.toString() + getExtension());
        logger.info("Compressing file {} to {}", inputFile, outputFile);
        
        try (FileOutputStream fos = new FileOutputStream(outputFile.toFile());
             ZipOutputStream zos = new ZipOutputStream(fos);
             FileInputStream fis = new FileInputStream(inputFile.toFile())) {
            
            ZipEntry zipEntry = new ZipEntry(inputFile.getFileName().toString());
            zos.putNextEntry(zipEntry);
            
            byte[] buffer = new byte[BUFFER_SIZE];
            int length;
            while ((length = fis.read(buffer)) >= 0) {
                zos.write(buffer, 0, length);
            }
            zos.closeEntry();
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
        logger.info("Decompressing file {}", inputFile);
        
        try (FileInputStream fis = new FileInputStream(inputFile.toFile());
             ZipInputStream zis = new ZipInputStream(fis)) {
            
            ZipEntry zipEntry = zis.getNextEntry();
            if (zipEntry == null) {
                throw new IOException("ZIP file is empty: " + inputFile);
            }
            
            Path parent = inputFile.getParent();
            Path outputFile = (parent != null ? parent : Paths.get(".")).resolve(zipEntry.getName());
            try (FileOutputStream fos = new FileOutputStream(outputFile.toFile())) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int length;
                while ((length = zis.read(buffer)) >= 0) {
                    fos.write(buffer, 0, length);
                }
            }
            zis.closeEntry();
            logger.info("Decompression successful: {}", outputFile);
            return outputFile;
        } catch (IOException e) {
            logger.error("Error decompressing file {}", inputFile, e);
            throw e;
        }
    }

    @Override
    public String getExtension() {
        return ".zip";
    }

    @Override
    public String getAlgorithmName() {
        return "ZIP";
    }
}
