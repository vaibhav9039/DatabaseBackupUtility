package com.dbbackup.db;

/**
 * Factory for creating the appropriate DatabaseConnector based on the database type.
 */
public class DatabaseConnectorFactory {

    private DatabaseConnectorFactory() {
        // Prevent instantiation
    }

    /**
     * Creates a DatabaseConnector for the specified database type.
     *
     * @param dbType the database type (e.g., mysql, postgresql, mongodb, sqlite)
     * @return the appropriate DatabaseConnector implementation
     * @throws IllegalArgumentException if the database type is not supported
     */
    public static DatabaseConnector create(String dbType) {
        if (dbType == null) {
            throw new IllegalArgumentException("Database type cannot be null");
        }

        switch (dbType.toLowerCase().trim()) {
            case "mysql":
                return new MySQLConnector();
            case "postgresql":
            case "postgres":
                return new PostgreSQLConnector();
            case "mongodb":
            case "mongo":
                return new MongoDBConnector();
            case "sqlite":
                return new SQLiteConnector();
            default:
                throw new IllegalArgumentException("Unsupported database type: " + dbType);
        }
    }
}
