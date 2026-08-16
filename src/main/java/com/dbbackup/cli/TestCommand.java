package com.dbbackup.cli;

import com.dbbackup.db.ConnectionParams;
import com.dbbackup.db.DatabaseConnector;
import com.dbbackup.db.DatabaseConnectorFactory;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParentCommand;

import java.nio.file.Path;

@Command(name = "test", description = "Test database connectivity")
public class TestCommand implements Runnable {

    @ParentCommand
    private MainCommand parentCommand;

    @Option(names = "--db-type", required = true)
    private String dbType;

    @Option(names = "--host", defaultValue = "localhost")
    private String host;

    @Option(names = "--port")
    private Integer port;

    @Option(names = {"-u", "--user"})
    private String user;

    @Option(names = {"-p", "--password"}, interactive = true)
    private String password;

    @Option(names = {"-d", "--database"})
    private String database;

    @Option(names = "--db-path")
    private String dbPath;

    @Option(names = {"-c", "--config"})
    private Path configFile;

    @Override
    public void run() {
        try {
            ConnectionParams params = new ConnectionParams();
            params.setHost(host);
            params.setPort(port != null ? port : 0);
            params.setUsername(user);
            params.setPassword(password);
            params.setDatabase(database);
            params.setDatabasePath(dbPath);

            DatabaseConnector connector = DatabaseConnectorFactory.create(dbType);
            connector.testConnection(params);
            
            System.out.println(CommandLine.Help.Ansi.AUTO.string("@|bold,green \u2714 Connection successful!|@"));
        } catch (Exception e) {
            System.err.println(CommandLine.Help.Ansi.AUTO.string("@|bold,red \u2718 Connection failed: |@" + e.getMessage()));
            throw new CommandLine.ExecutionException(new CommandLine(this), "Test connection failed", e);
        }
    }
}
