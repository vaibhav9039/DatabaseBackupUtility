package com.dbbackup.encrypt;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.security.spec.KeySpec;

/**
 * AES-256-GCM implementation of EncryptionEngine.
 */
public class AesEncryptor implements EncryptionEngine {
    private static final Logger logger = LoggerFactory.getLogger(AesEncryptor.class);
    
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int SALT_LENGTH = 16;
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH_BIT = 128;
    private static final int ITERATIONS = 65536;
    private static final int KEY_LENGTH = 256;
    
    public AesEncryptor() {
    }

    @Override
    public Path encrypt(Path inputFile, String passphrase) throws Exception {
        Path outputFile = Paths.get(inputFile.toString() + getExtension());
        logger.info("Encrypting file {} to {}", inputFile, outputFile);
        
        try {
            SecureRandom random = new SecureRandom();
            byte[] salt = new byte[SALT_LENGTH];
            random.nextBytes(salt);
            
            byte[] iv = new byte[IV_LENGTH];
            random.nextBytes(iv);
            
            SecretKey secretKey = deriveKey(passphrase, salt);
            
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(TAG_LENGTH_BIT, iv));
            
            byte[] inputBytes = Files.readAllBytes(inputFile);
            byte[] cipherText = cipher.doFinal(inputBytes);
            
            try (FileOutputStream fos = new FileOutputStream(outputFile.toFile())) {
                fos.write(salt);
                fos.write(iv);
                fos.write(cipherText);
            }
            logger.info("Encryption successful: {}", outputFile);
            return outputFile;
        } catch (Exception e) {
            logger.error("Error encrypting file {}", inputFile, e);
            Files.deleteIfExists(outputFile);
            throw e;
        }
    }

    @Override
    public Path decrypt(Path inputFile, String passphrase) throws Exception {
        String filename = inputFile.getFileName().toString();
        if (!filename.endsWith(getExtension())) {
            throw new IllegalArgumentException("File does not end with " + getExtension());
        }
        
        String outputFilename = filename.substring(0, filename.length() - getExtension().length());
        Path parent = inputFile.getParent();
        Path outputFile = (parent != null ? parent : Paths.get(".")).resolve(outputFilename);
        
        logger.info("Decrypting file {} to {}", inputFile, outputFile);
        
        try (FileInputStream fis = new FileInputStream(inputFile.toFile())) {
            byte[] salt = new byte[SALT_LENGTH];
            if (fis.read(salt) != SALT_LENGTH) {
                throw new IllegalArgumentException("Invalid file format: missing salt");
            }
            
            byte[] iv = new byte[IV_LENGTH];
            if (fis.read(iv) != IV_LENGTH) {
                throw new IllegalArgumentException("Invalid file format: missing iv");
            }
            
            byte[] cipherText = fis.readAllBytes();
            
            SecretKey secretKey = deriveKey(passphrase, salt);
            
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(TAG_LENGTH_BIT, iv));
            
            byte[] plainText = cipher.doFinal(cipherText);
            
            try (FileOutputStream fos = new FileOutputStream(outputFile.toFile())) {
                fos.write(plainText);
            }
            logger.info("Decryption successful: {}", outputFile);
            return outputFile;
        } catch (Exception e) {
            logger.error("Error decrypting file {}", inputFile, e);
            Files.deleteIfExists(outputFile);
            throw e;
        }
    }

    private SecretKey deriveKey(String password, byte[] salt) throws Exception {
        SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH);
        SecretKey tmp = factory.generateSecret(spec);
        return new SecretKeySpec(tmp.getEncoded(), "AES");
    }

    @Override
    public String getExtension() {
        return ".enc";
    }

    @Override
    public String getAlgorithmName() {
        return "AES-256-GCM";
    }
}
