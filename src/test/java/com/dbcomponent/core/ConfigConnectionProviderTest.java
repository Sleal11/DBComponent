package com.dbcomponent.core;

import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

/** La configuración debe funcionar con y sin credenciales, y con varios perfiles. */
class ConfigConnectionProviderTest {

    @Test
    void sqliteNoRequiereUsuarioNiContrasena() throws SQLException {
        ConfigConnectionProvider provider =
            ConfigConnectionProvider.fromUrl("jdbc:sqlite::memory:", null, null, 5);

        assertNotNull(provider.getConnection());
        provider.close();
    }

    @Test
    void perfilHeredaLasClavesPlanasCuandoFaltanValores() {
        Properties props = new Properties();
        props.setProperty("db.url", "jdbc:sqlite::memory:");
        props.setProperty("db.user", "postgres");
        props.setProperty("db.profiles.sqlite.url", "jdbc:sqlite:./otra.db");

        ConfigConnectionProvider sqlite = ConfigConnectionProvider.fromProfile(props, "sqlite");
        assertEquals("jdbc:sqlite:./otra.db", sqlite.getUrl());

        ConfigConnectionProvider heredado = ConfigConnectionProvider.fromProfile(props, "postgres");
        assertEquals("jdbc:sqlite::memory:", heredado.getUrl());
    }

    @Test
    void registroExponeAmbosGestores() {
        Properties props = new Properties();
        props.setProperty("db.url", "jdbc:postgresql://localhost:5432/dbcomponent_db");
        props.setProperty("db.user", "postgres");
        props.setProperty("db.profiles.sqlite.url", "jdbc:sqlite:./dbcomponent_demo.db");

        ConnectionProviderRegistry registry = ConnectionProviderRegistry.fromProperties(props);

        assertTrue(registry.names().containsAll(List.of("postgres", "sqlite")));
        assertEquals("postgres", registry.activeName());
        assertTrue(registry.get("sqlite").getDescription().startsWith("jdbc:sqlite:"));
        assertTrue(new SqliteDialect().isDuplicateKey(new java.sql.SQLException(
            "[SQLITE_CONSTRAINT_UNIQUE] A UNIQUE constraint failed", "23000", 19)));
    }
}
