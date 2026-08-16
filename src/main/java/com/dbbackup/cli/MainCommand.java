package com.dbbackup.cli;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Path;

/**
 * Root Picocli command.
 */
@Command(name = "dbbackup",
         mixinStandardHelpOptions = true,
         version = "dbbackup 1.0.0",
         description = "Database Backup & Restore CLI Utility",
         subcommands = {
                 BackupCommand.class,
                 RestoreCommand.class,
                 TestCommand.class,
                 ScheduleCommand.class,
                 HistoryCommand.class
         })
public class MainCommand implements Runnable {

    @Option(names = {"-c", "--config"}, description = "Path to configuration file")
    public Path configFile;

    @Option(names = {"-v", "--verbose"}, description = "Enable verbose logging")
    public boolean verbose;

    @Override
    public void run() {
        // If no subcommand is specified, show help
        CommandLine.usage(this, System.out);
    }

    public static void main(String[] args) {
        CommandLine cmd = new CommandLine(new MainCommand());
        cmd.setExecutionStrategy(new CommandLine.RunLast());
        cmd.setColorScheme(CommandLine.Help.defaultColorScheme(CommandLine.Help.Ansi.AUTO));
        int exitCode = cmd.execute(args);
        System.exit(exitCode);
    }
}
