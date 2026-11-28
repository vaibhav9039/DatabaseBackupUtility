package com.dbbackup.db;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseConnectorFactoryTest {

    @Test
    void createsExpectedConnectorImplementations() {
        assertInstanceOf(MySQLConnector.class, DatabaseConnectorFactory.create("mysql"));
        assertInstanceOf(PostgreSQLConnector.class, DatabaseConnectorFactory.create("postgresql"));
        assertInstanceOf(PostgreSQLConnector.class, DatabaseConnectorFactory.create("POSTGRES"));
        assertInstanceOf(MongoDBConnector.class, DatabaseConnectorFactory.create("mongodb"));
        assertInstanceOf(MongoDBConnector.class, DatabaseConnectorFactory.create("mongo"));
        assertInstanceOf(SQLiteConnector.class, DatabaseConnectorFactory.create("sqlite"));
    }

    @Test
    void rejectsNullOrUnsupportedTypes() {
        assertThrows(IllegalArgumentException.class, () -> DatabaseConnectorFactory.create(null));
        assertThrows(IllegalArgumentException.class, () -> DatabaseConnectorFactory.create("oracle"));
    }
}
