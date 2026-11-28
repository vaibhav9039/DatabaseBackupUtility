package com.dbbackup.compress;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CompressionEngineTest {

    @Test
    void gzipRoundTrip(@TempDir Path tempDir) throws Exception {
        GzipCompressor gzip = new GzipCompressor();
        assertEquals(".gz", gzip.getExtension());
        assertEquals("GZIP", gzip.getAlgorithmName());

        Path input = tempDir.resolve("backup.sql");
        String payload = "SELECT * FROM events;\n".repeat(500);
        Files.writeString(input, payload, StandardCharsets.UTF_8);

        Path compressed = gzip.compress(input);
        assertTrue(Files.exists(compressed));
        assertTrue(compressed.toString().endsWith(".gz"));
        assertTrue(Files.size(compressed) < Files.size(input));

        Files.delete(input);
        Path decompressed = gzip.decompress(compressed);
        assertEquals(payload, Files.readString(decompressed, StandardCharsets.UTF_8));
    }

    @Test
    void zipRoundTrip(@TempDir Path tempDir) throws Exception {
        ZipCompressor zip = new ZipCompressor();
        assertEquals(".zip", zip.getExtension());
        assertEquals("ZIP", zip.getAlgorithmName());

        Path input = tempDir.resolve("backup.dump");
        String payload = "INSERT INTO orders VALUES (1, 99.95);\n".repeat(500);
        Files.writeString(input, payload, StandardCharsets.UTF_8);

        Path compressed = zip.compress(input);
        assertTrue(Files.exists(compressed));
        assertTrue(compressed.toString().endsWith(".zip"));
        assertTrue(Files.size(compressed) < Files.size(input));

        Files.delete(input);
        Path decompressed = zip.decompress(compressed);
        assertEquals(payload, Files.readString(decompressed, StandardCharsets.UTF_8));
    }

    @Test
    void gzipDecompressRejectsWrongExtension(@TempDir Path tempDir) throws Exception {
        GzipCompressor gzip = new GzipCompressor();
        Path file = tempDir.resolve("backup.sql");
        Files.writeString(file, "not gzipped");

        assertThrows(IllegalArgumentException.class, () -> gzip.decompress(file));
    }
}
