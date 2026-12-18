package com.smartfood.persistence.sqlite;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.Properties;

/** Transactional local persistence for the desktop demo's application snapshot. */
public final class SqliteSnapshotStore {
    private static final int SCHEMA_VERSION = 1;
    private static final int SNAPSHOT_ID = 1;

    private final Path databaseFile;

    public SqliteSnapshotStore(Path databaseFile) {
        if (databaseFile == null) {
            throw new IllegalArgumentException("Database path is required");
        }
        this.databaseFile = databaseFile.toAbsolutePath().normalize();
    }

    /** Returns null when this database has no saved application state yet. */
    public Properties load() {
        try (Connection connection = open(); Statement statement = connection.createStatement()) {
            ensureSchema(statement);
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT schema_version, payload FROM local_snapshot WHERE snapshot_id = ?")) {
                query.setInt(1, SNAPSHOT_ID);
                try (ResultSet result = query.executeQuery()) {
                    if (!result.next()) {
                        return null;
                    }
                    int version = result.getInt("schema_version");
                    if (version > SCHEMA_VERSION) {
                        throw new IllegalStateException("Local data was created by a newer application version");
                    }
                    Properties properties = new Properties();
                    try (ByteArrayInputStream input = new ByteArrayInputStream(result.getBytes("payload"))) {
                        properties.load(input);
                    }
                    return properties;
                }
            }
        } catch (SQLException | IOException e) {
            throw new IllegalStateException("Could not load the local SQLite database", e);
        }
    }

    /** Stores a complete snapshot using a single SQLite transaction. */
    public void save(Properties properties) {
        if (properties == null) {
            throw new IllegalArgumentException("Application state is required");
        }
        try {
            Files.createDirectories(databaseFile.getParent());
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            properties.store(output, "Smart Food local application state");
            try (Connection connection = open()) {
                connection.setAutoCommit(false);
                try (Statement statement = connection.createStatement()) {
                    ensureSchema(statement);
                }
                try (PreparedStatement upsert = connection.prepareStatement(
                        "INSERT INTO local_snapshot(snapshot_id, schema_version, payload, saved_at) VALUES(?, ?, ?, ?) "
                                + "ON CONFLICT(snapshot_id) DO UPDATE SET schema_version=excluded.schema_version, "
                                + "payload=excluded.payload, saved_at=excluded.saved_at")) {
                    upsert.setInt(1, SNAPSHOT_ID);
                    upsert.setInt(2, SCHEMA_VERSION);
                    upsert.setBytes(3, output.toByteArray());
                    upsert.setString(4, Instant.now().toString());
                    upsert.executeUpdate();
                }
                connection.commit();
            }
        } catch (SQLException | IOException e) {
            throw new IllegalStateException("Could not save the local SQLite database", e);
        }
    }

    private Connection open() throws SQLException, IOException {
        Path parent = databaseFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        return DriverManager.getConnection("jdbc:sqlite:" + databaseFile);
    }

    private static void ensureSchema(Statement statement) throws SQLException {
        statement.execute("CREATE TABLE IF NOT EXISTS local_snapshot ("
                + "snapshot_id INTEGER PRIMARY KEY CHECK (snapshot_id = 1), "
                + "schema_version INTEGER NOT NULL, "
                + "payload BLOB NOT NULL, "
                + "saved_at TEXT NOT NULL)");
    }
}
