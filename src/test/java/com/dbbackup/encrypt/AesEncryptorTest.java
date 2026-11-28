package com.dbbackup.encrypt;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.crypto.AEADBadTagException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AesEncryptorTest {

    private final AesEncryptor encryptor = new AesEncryptor();

    @Test
    void encryptAndDecryptRoundTrip(@TempDir Path tempDir) throws Exception {
        Path original = tempDir.resolve("sample.sql");
        String content = "CREATE TABLE users (id INT PRIMARY KEY, name VARCHAR(100));\nINSERT INTO users VALUES (1, 'Alice');";
        Files.writeString(original, content, StandardCharsets.UTF_8);

        Path encrypted = encryptor.encrypt(original, "SuperSecretPassphrase!123");
        assertTrue(Files.exists(encrypted));
        assertTrue(encrypted.toString().endsWith(".enc"));
        assertNotEquals(content, Files.readString(encrypted, StandardCharsets.ISO_8859_1));

        Files.delete(original);

        Path decrypted = encryptor.decrypt(encrypted, "SuperSecretPassphrase!123");
        assertTrue(Files.exists(decrypted));
        assertEquals(original.getFileName(), decrypted.getFileName());
        assertEquals(content, Files.readString(decrypted, StandardCharsets.UTF_8));
    }

    @Test
    void decryptWithWrongPassphraseFails(@TempDir Path tempDir) throws Exception {
        Path original = tempDir.resolve("secret.sql");
        Files.writeString(original, "SENSITIVE DATA", StandardCharsets.UTF_8);

        Path encrypted = encryptor.encrypt(original, "correct-password");
        Files.delete(original);

        assertThrows(AEADBadTagException.class, () ->
                encryptor.decrypt(encrypted, "wrong-password"));
    }

    @Test
    void encryptUsesRandomSaltAndIv(@TempDir Path tempDir) throws Exception {
        Path file1 = tempDir.resolve("a.txt");
        Path file2 = tempDir.resolve("b.txt");
        Files.writeString(file1, "identical payload");
        Files.writeString(file2, "identical payload");

        byte[] enc1 = Files.readAllBytes(encryptor.encrypt(file1, "same-pass"));
        byte[] enc2 = Files.readAllBytes(encryptor.encrypt(file2, "same-pass"));

        assertFalse(java.util.Arrays.equals(enc1, enc2));
    }

    @Test
    void decryptRejectsInvalidExtension(@TempDir Path tempDir) throws Exception {
        Path invalid = tempDir.resolve("plain.sql");
        Files.writeString(invalid, "data");

        assertThrows(IllegalArgumentException.class, () ->
                encryptor.decrypt(invalid, "pass"));
    }
}
