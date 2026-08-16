package com.dbbackup.encrypt;

import java.nio.file.Path;

/**
 * Strategy interface for encrypting and decrypting backup files.
 */
public interface EncryptionEngine {

    /**
     * Encrypts the input file using the provided passphrase.
     *
     * @param inputFile  the file to encrypt
     * @param passphrase the encryption passphrase
     * @return path to the encrypted file
     * @throws Exception if encryption fails
     */
    Path encrypt(Path inputFile, String passphrase) throws Exception;

    /**
     * Decrypts the input file using the provided passphrase.
     *
     * @param encryptedFile the encrypted file
     * @param passphrase    the decryption passphrase
     * @return path to the decrypted file
     * @throws Exception if decryption fails
     */
    Path decrypt(Path encryptedFile, String passphrase) throws Exception;

    /**
     * Returns the file extension appended by this encryptor (e.g., ".enc").
     *
     * @return file extension
     */
    String getExtension();

    /**
     * Returns the human-readable name of this encryption algorithm.
     *
     * @return algorithm name (e.g., "AES-256-GCM")
     */
    String getAlgorithmName();
}
