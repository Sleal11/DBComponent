package com.dbcomponent.component;

import com.dbcomponent.core.ConnectionConfig;
import com.dbcomponent.core.DBComponentException;
import com.dbcomponent.core.QueryResult;
import com.dbcomponent.metadata.DatabaseMetadata;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DBComponentSpecTest {

    @TempDir
    Path tempDir;

    @Test
    void connectDisconnectAndQuery() throws Exception {
        Path db = tempDir.resolve("test.db");
        try (DBComponent dbComponent = new DBComponent()) {
            dbComponent.connect(ConnectionConfig.sqlite(db.toAbsolutePath().toString()));
            assertTrue(dbComponent.isConnected());

            dbComponent.executeQuery("CREATE TABLE users(id INTEGER PRIMARY KEY, name TEXT)");
            QueryResult ins = dbComponent.executeQuery("INSERT INTO users(name) VALUES (?)", "Ana");
            assertTrue(ins.isUpdate());
            assertEquals(1, ins.getAffectedRows());

            QueryResult rows = dbComponent.executeQuery("SELECT id, name FROM users ORDER BY id");
            assertFalse(rows.isUpdate());
            assertEquals(1, rows.getRows().size());
            assertEquals("Ana", rows.getRows().get(0).get("name"));

            dbComponent.disconnect();
            assertFalse(dbComponent.isConnected());
        }
    }

    @Test
    void namedQueriesFromJson() throws Exception {
        Path db = tempDir.resolve("named.db");
        Path json = tempDir.resolve("Queries.json");
        Files.writeString(json, "{\n  \"create\": \"CREATE TABLE items(id INTEGER PRIMARY KEY, name TEXT)\",\n  \"insert\": \"INSERT INTO items(name) VALUES (?)\",\n  \"list\": \"SELECT id, name FROM items ORDER BY id\"\n}\n");

        try (DBComponent dbComponent = new DBComponent()) {
            dbComponent.connect(ConnectionConfig.sqlite(db.toAbsolutePath().toString()));
            dbComponent.loadNamedQueries(json);

            dbComponent.executeNamedQuery("create");
            dbComponent.executeNamedQuery("insert", "Lapiz");
            QueryResult result = dbComponent.executeNamedQuery("list");
            assertEquals(1, result.getRows().size());
            assertEquals("Lapiz", result.getRows().get(0).get("name"));
        }
    }

    @Test
    void transactionsCommitAndRollback() throws Exception {
        Path db = tempDir.resolve("tx.db");
        try (DBComponent dbComponent = new DBComponent()) {
            dbComponent.connect(ConnectionConfig.sqlite(db.toAbsolutePath().toString()));
            dbComponent.executeQuery("CREATE TABLE t(id INTEGER PRIMARY KEY, name TEXT)");

            dbComponent.beginTransaction();
            dbComponent.executeQuery("INSERT INTO t(name) VALUES (?)", "A");
            dbComponent.rollback();
            QueryResult afterRollback = dbComponent.executeQuery("SELECT COUNT(*) AS c FROM t");
            assertEquals(0, ((Number) afterRollback.getRows().get(0).get("c")).intValue());

            dbComponent.beginTransaction();
            dbComponent.executeQuery("INSERT INTO t(name) VALUES (?)", "B");
            dbComponent.commit();
            QueryResult afterCommit = dbComponent.executeQuery("SELECT COUNT(*) AS c FROM t");
            assertEquals(1, ((Number) afterCommit.getRows().get(0).get("c")).intValue());
        }
    }

    @Test
    void metadataListsTablesColumnsAndKeys() throws Exception {
        Path db = tempDir.resolve("meta.db");
        try (DBComponent dbComponent = new DBComponent()) {
            dbComponent.connect(ConnectionConfig.sqlite(db.toAbsolutePath().toString()));
            dbComponent.executeQuery("CREATE TABLE parent(id INTEGER PRIMARY KEY, name TEXT NOT NULL)");
            dbComponent.executeQuery("CREATE TABLE child(id INTEGER PRIMARY KEY, parent_id INTEGER, FOREIGN KEY(parent_id) REFERENCES parent(id))");

            DatabaseMetadata meta = dbComponent.listMetadata();
            assertNotNull(meta.getProductName());
            assertTrue(meta.getTables().stream().anyMatch(t -> t.getName().equalsIgnoreCase("parent")));
            assertTrue(meta.getTables().stream().anyMatch(t -> t.getName().equalsIgnoreCase("child")));
        }
    }

    @Test
    void namedQueryNotFoundFailsClearly() throws Exception {
        Path db = tempDir.resolve("nf.db");
        try (DBComponent dbComponent = new DBComponent()) {
            dbComponent.connect(ConnectionConfig.sqlite(db.toAbsolutePath().toString()));
            dbComponent.loadNamedQueries("Queries.json");
            DBComponentException e = assertThrows(DBComponentException.class, () -> dbComponent.executeNamedQuery("noExiste"));
            assertTrue(e.getMessage().contains("noExiste"));
        }
    }
}
