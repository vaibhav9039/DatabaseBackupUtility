package com.dbbackup.cli;

import com.dbbackup.logging.BackupHistoryManager;
import com.dbbackup.core.BackupMetadata;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParentCommand;

import java.nio.file.Paths;
import java.util.List;

@Command(name = "history", description = "View backup history")
public class HistoryCommand implements Runnable {

    @ParentCommand
    private MainCommand parentCommand;

    @Option(names = {"-n", "--last"}, defaultValue = "10", description = "number of entries to show")
    private int last;

    @Option(names = "--history-file", defaultValue = "dbbackup-history.json", description = "path to history file")
    private String historyFile;

    @Override
    public void run() {
        try {
            BackupHistoryManager historyManager = new BackupHistoryManager(historyFile);
            List<BackupMetadata> history = historyManager.getHistory(last);

            System.out.printf("%-10s %-15s %-12s %-12s %-10s %-10s %-20s%n",
                    "ID", "Database", "Type", "Size", "Duration", "Status", "Timestamp");
            System.out.println("-".repeat(95));

            for (BackupMetadata meta : history) {
                String shortId = meta.getBackupId() != null && meta.getBackupId().length() >= 8 
                        ? meta.getBackupId().substring(0, 8) 
                        : meta.getBackupId();
                
                System.out.printf("%-10s %-15s %-12s %-12d %-10d %-10s %-20s%n",
                        shortId,
                        meta.getDatabaseType(),
                        meta.getBackupType(),
                        meta.getOriginalSizeBytes(),
                        meta.getDurationMs(),
                        meta.getStatus(),
                        meta.getStartTime());
            }

        } catch (Exception e) {
            System.err.println("Error reading history: " + e.getMessage());
            throw new CommandLine.ExecutionException(new CommandLine(this), "History retrieval failed", e);
        }
    }
}
