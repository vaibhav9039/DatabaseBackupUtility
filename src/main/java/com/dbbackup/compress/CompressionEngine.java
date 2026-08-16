package com.dbbackup.compress;

import java.nio.file.Path;

/**
 * Strategy interface for compression/decompression of backup files.
 */
public interface CompressionEngine {

    /**
     * Compresses the input file and returns the path to the compressed output.
     *
     * @param inputFile the file to compress
     * @return path to the compressed file
     * @throws Exception if compression fails
     */
    Path compress(Path inputFile) throws Exception;

    /**
     * Decompresses the input file and returns the path to the decompressed output.
     *
     * @param compressedFile the compressed file
     * @return path to the decompressed file
     * @throws Exception if decompression fails
     */
    Path decompress(Path compressedFile) throws Exception;

    /**
     * Returns the file extension appended by this compressor (e.g., ".gz", ".zip").
     *
     * @return file extension
     */
    String getExtension();

    /**
     * Returns the human-readable name of this compression algorithm.
     *
     * @return algorithm name
     */
    String getAlgorithmName();
}
