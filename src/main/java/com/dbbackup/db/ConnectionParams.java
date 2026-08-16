package com.dbbackup.db;

/**
 * Holds database connection parameters for all supported DBMS types.
 * Not all fields are relevant for every database type (e.g., SQLite only needs databasePath).
 */
public class ConnectionParams {

    private String host = "localhost";
    private int port;
    private String username;
    private String password;
    private String database;
    private String databasePath;      // For SQLite: path to the .db file
    private String authSource;        // For MongoDB: authentication database
    private String authenticationDb;  // For MongoDB: auth database
    private boolean ssl = false;
    private String sslCertPath;
    private String additionalParams;  // Extra connection string parameters

    public ConnectionParams() {}

    // --- Builder-style setters ---

    public ConnectionParams host(String host) { this.host = host; return this; }
    public ConnectionParams port(int port) { this.port = port; return this; }
    public ConnectionParams username(String username) { this.username = username; return this; }
    public ConnectionParams password(String password) { this.password = password; return this; }
    public ConnectionParams database(String database) { this.database = database; return this; }
    public ConnectionParams databasePath(String databasePath) { this.databasePath = databasePath; return this; }
    public ConnectionParams authSource(String authSource) { this.authSource = authSource; return this; }
    public ConnectionParams authenticationDb(String authenticationDb) { this.authenticationDb = authenticationDb; return this; }
    public ConnectionParams ssl(boolean ssl) { this.ssl = ssl; return this; }
    public ConnectionParams sslCertPath(String sslCertPath) { this.sslCertPath = sslCertPath; return this; }
    public ConnectionParams additionalParams(String additionalParams) { this.additionalParams = additionalParams; return this; }

    // --- Standard getters ---

    public String getHost() { return host; }
    public int getPort() { return port; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getDatabase() { return database; }
    public String getDatabasePath() { return databasePath; }
    public String getAuthSource() { return authSource; }
    public String getAuthenticationDb() { return authenticationDb; }
    public boolean isSsl() { return ssl; }
    public String getSslCertPath() { return sslCertPath; }
    public String getAdditionalParams() { return additionalParams; }

    // --- Standard setters (for Jackson deserialization) ---

    public void setHost(String host) { this.host = host; }
    public void setPort(int port) { this.port = port; }
    public void setUsername(String username) { this.username = username; }
    public void setPassword(String password) { this.password = password; }
    public void setDatabase(String database) { this.database = database; }
    public void setDatabasePath(String databasePath) { this.databasePath = databasePath; }
    public void setAuthSource(String authSource) { this.authSource = authSource; }
    public void setAuthenticationDb(String authenticationDb) { this.authenticationDb = authenticationDb; }
    public void setSsl(boolean ssl) { this.ssl = ssl; }
    public void setSslCertPath(String sslCertPath) { this.sslCertPath = sslCertPath; }
    public void setAdditionalParams(String additionalParams) { this.additionalParams = additionalParams; }

    /**
     * Returns a display-safe connection summary (password masked).
     */
    public String toDisplayString() {
        if (databasePath != null && !databasePath.isEmpty()) {
            return String.format("SQLite[%s]", databasePath);
        }
        return String.format("%s@%s:%d/%s", 
            username != null ? username : "?", 
            host, port, 
            database != null ? database : "?");
    }

    @Override
    public String toString() {
        return toDisplayString();
    }
}
