package com.dbbackup.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Utility for running external processes (mysqldump, pg_dump, mongodump, etc.)
 * with proper stream handling, timeout management, and cross-platform support.
 */
public class ProcessRunner {

    private static final Logger logger = LoggerFactory.getLogger(ProcessRunner.class);
    private static final long DEFAULT_TIMEOUT_MINUTES = 120; // 2 hours

    /**
     * Result of a process execution.
     */
    public static class Result {
        private final int exitCode;
        private final String stdout;
        private final String stderr;

        public Result(int exitCode, String stdout, String stderr) {
            this.exitCode = exitCode;
            this.stdout = stdout;
            this.stderr = stderr;
        }

        public int getExitCode() { return exitCode; }
        public String getStdout() { return stdout; }
        public String getStderr() { return stderr; }
        public boolean isSuccess() { return exitCode == 0; }

        @Override
        public String toString() {
            return String.format("Result{exitCode=%d, stdout=%d chars, stderr=%d chars}",
                    exitCode, stdout.length(), stderr.length());
        }
    }

    /**
     * Runs a command and captures both stdout and stderr.
     *
     * @param command list of command and arguments
     * @return the process result
     * @throws IOException          if the process cannot be started
     * @throws InterruptedException if the process is interrupted
     */
    public static Result run(List<String> command) throws IOException, InterruptedException {
        return run(command, null, null, DEFAULT_TIMEOUT_MINUTES);
    }

    /**
     * Runs a command with environment variables and a working directory.
     *
     * @param command    list of command and arguments
     * @param env        additional environment variables (may be null)
     * @param workDir    working directory (may be null for current dir)
     * @param timeoutMin timeout in minutes
     * @return the process result
     * @throws IOException          if the process cannot be started
     * @throws InterruptedException if the process is interrupted
     */
    public static Result run(List<String> command, Map<String, String> env,
                             Path workDir, long timeoutMin)
            throws IOException, InterruptedException {

        logger.debug("Executing: {}", maskCommand(command));

        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(false);

        if (workDir != null) {
            pb.directory(workDir.toFile());
        }
        if (env != null) {
            pb.environment().putAll(env);
        }

        Process process = pb.start();

        // Read stdout and stderr concurrently to avoid deadlocks
        StringBuilder stdout = new StringBuilder();
        StringBuilder stderr = new StringBuilder();

        Thread stdoutReader = new Thread(() -> readStream(process.getInputStream(), stdout), "stdout-reader");
        Thread stderrReader = new Thread(() -> readStream(process.getErrorStream(), stderr), "stderr-reader");

        stdoutReader.start();
        stderrReader.start();

        boolean finished = process.waitFor(timeoutMin, TimeUnit.MINUTES);

        stdoutReader.join(5000);
        stderrReader.join(5000);

        if (!finished) {
            process.destroyForcibly();
            throw new IOException("Process timed out after " + timeoutMin + " minutes: " + maskCommand(command));
        }

        Result result = new Result(process.exitValue(), stdout.toString(), stderr.toString());

        if (!result.isSuccess()) {
            logger.error("Process exited with code {}: {}", result.getExitCode(), result.getStderr());
        } else {
            logger.debug("Process completed successfully");
        }

        return result;
    }

    /**
     * Runs a command and pipes stdout directly to a file (for large dumps).
     *
     * @param command    list of command and arguments
     * @param outputFile file to write stdout to
     * @param env        additional environment variables (may be null)
     * @param timeoutMin timeout in minutes
     * @return exit code and stderr (stdout goes to file)
     * @throws IOException          if the process cannot be started
     * @throws InterruptedException if the process is interrupted
     */
    public static Result runWithOutputFile(List<String> command, Path outputFile,
                                           Map<String, String> env, long timeoutMin)
            throws IOException, InterruptedException {

        logger.debug("Executing with file output [{}]: {}", outputFile, maskCommand(command));

        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectOutput(outputFile.toFile());

        if (env != null) {
            pb.environment().putAll(env);
        }

        Process process = pb.start();

        StringBuilder stderr = new StringBuilder();
        Thread stderrReader = new Thread(() -> readStream(process.getErrorStream(), stderr), "stderr-reader");
        stderrReader.start();

        boolean finished = process.waitFor(timeoutMin, TimeUnit.MINUTES);
        stderrReader.join(5000);

        if (!finished) {
            process.destroyForcibly();
            throw new IOException("Process timed out after " + timeoutMin + " minutes");
        }

        return new Result(process.exitValue(), "(output redirected to file)", stderr.toString());
    }

    /**
     * Runs a command and pipes a file as stdin (for restore operations).
     *
     * @param command   list of command and arguments
     * @param inputFile file to use as stdin
     * @param env       additional environment variables (may be null)
     * @param timeoutMin timeout in minutes
     * @return the process result
     * @throws IOException          if the process cannot be started
     * @throws InterruptedException if the process is interrupted
     */
    public static Result runWithInputFile(List<String> command, Path inputFile,
                                          Map<String, String> env, long timeoutMin)
            throws IOException, InterruptedException {

        logger.debug("Executing with file input [{}]: {}", inputFile, maskCommand(command));

        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectInput(inputFile.toFile());

        if (env != null) {
            pb.environment().putAll(env);
        }

        Process process = pb.start();

        StringBuilder stdout = new StringBuilder();
        StringBuilder stderr = new StringBuilder();

        Thread stdoutReader = new Thread(() -> readStream(process.getInputStream(), stdout), "stdout-reader");
        Thread stderrReader = new Thread(() -> readStream(process.getErrorStream(), stderr), "stderr-reader");

        stdoutReader.start();
        stderrReader.start();

        boolean finished = process.waitFor(timeoutMin, TimeUnit.MINUTES);
        stdoutReader.join(5000);
        stderrReader.join(5000);

        if (!finished) {
            process.destroyForcibly();
            throw new IOException("Process timed out after " + timeoutMin + " minutes");
        }

        return new Result(process.exitValue(), stdout.toString(), stderr.toString());
    }

    /**
     * Checks if a command-line tool is available on the system PATH.
     *
     * @param command the command to check (e.g., "mysqldump")
     * @return true if the command is found
     */
    public static boolean isAvailable(String command) {
        try {
            String checkCmd = isWindows() ? "where" : "which";
            Result result = run(List.of(checkCmd, command));
            return result.isSuccess();
        } catch (Exception e) {
            return false;
        }
    }

    private static void readStream(InputStream is, StringBuilder output) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append(System.lineSeparator());
            }
        } catch (IOException e) {
            logger.warn("Error reading process stream: {}", e.getMessage());
        }
    }

    /**
     * Masks sensitive parts of commands (passwords) for safe logging.
     */
    private static String maskCommand(List<String> command) {
        StringBuilder masked = new StringBuilder();
        boolean maskNext = false;
        for (String part : command) {
            if (masked.length() > 0) masked.append(" ");
            if (maskNext) {
                masked.append("****");
                maskNext = false;
            } else if (part.toLowerCase().contains("password") || part.equals("-p")) {
                masked.append(part);
                if (!part.contains("=")) {
                    maskNext = true;
                } else {
                    // --password=xxx → --password=****
                    int idx = part.indexOf('=');
                    masked.setLength(masked.length() - part.length());
                    masked.append(part, 0, idx + 1).append("****");
                }
            } else {
                masked.append(part);
            }
        }
        return masked.toString();
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }
}
