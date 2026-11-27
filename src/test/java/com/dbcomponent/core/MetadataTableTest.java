package com.dbcomponent.core;

import com.dbcomponent.record.FieldDefinition;
import com.dbcomponent.record.RecordDefinition;
import com.dbcomponent.record.RecordRow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

/** Una tabla existente se usa sin escribir una clase mapping por tabla. */
class MetadataTableTest {

    @TempDir
    Path tempDir;

    @Test
    void tablaExistenteConClaveAutogeneradaHaceCrudCompleto() throws Exception {
        Path database = tempDir.resolve("app.db");
        execute(database, """
            CREATE TABLE items (
                id       INTEGER PRIMARY KEY AUTOINCREMENT,
                name     TEXT NOT NULL,
                quantity INTEGER NOT NULL,
                price    NUMERIC
            )
            """);

        Properties props = new Properties();
        props.setProperty("db.active", "local");
        props.setProperty("db.profiles.local.url", "jdbc:sqlite:" + database.toAbsolutePath());
        props.setProperty("db.profiles.local.table", "items");
        props.setProperty("db.profiles.local.entityName", "Item");
        props.setProperty("db.profiles.local.entityPlural", "Items");
        props.setProperty("db.profiles.local.dialect", "sqlite");

        // Catálogo vacío: no hay ItemMapping ni ninguna clase por tabla.
        try (ConfiguredDataContextProvider contexts =
                 new ConfiguredDataContextProvider(props, Map.of(), null)) {
            DataContext context = contexts.get("local");
            context.open();

            RecordDefinition definition = context.service().definition();
            assertEquals("Item", definition.entityName());
            assertEquals("Items", definition.pluralName());
            assertEquals(List.of("id", "name", "quantity", "price"),
                definition.fields().stream().map(FieldDefinition::property).toList());
            assertEquals("id", definition.keyField().property());

            RecordRow created = context.service().insert(Map.of(
                "name", "Lápiz",
                "quantity", "3",
                "price", "12.50"));
            assertNotNull(created.id());
            assertEquals(1, context.service().count());
            assertEquals("Lápiz", context.service().findAll().get(0).display("name"));

            Map<String, Object> changes = new LinkedHashMap<>();
            changes.put("name", "Cuaderno");
            changes.put("quantity", "5");
            changes.put("price", "20");
            assertTrue(context.service().update(created.id(), changes));
            assertEquals("Cuaderno", context.service().findAll().get(0).display("name"));

            assertTrue(context.service().delete(created.id()));
            assertEquals(0, context.service().count());
        }
    }

    @Test
    void clavePrimariaManualNoSeTrataComoAutogenerada() throws Exception {
        Path database = tempDir.resolve("manual.db");
        execute(database, """
            CREATE TABLE codes (
                code        VARCHAR(20) PRIMARY KEY,
                description TEXT NOT NULL
            )
            """);

        Properties props = new Properties();
        props.setProperty("db.active", "codes");
        props.setProperty("db.profiles.codes.url", "jdbc:sqlite:" + database.toAbsolutePath());
        props.setProperty("db.profiles.codes.entity", "metadata");
        props.setProperty("db.profiles.codes.table", "codes");
        props.setProperty("db.profiles.codes.dialect", "sqlite");

        try (ConfiguredDataContextProvider contexts =
                 new ConfiguredDataContextProvider(props, Map.of(), null)) {
            DataContext context = contexts.get("codes");
            context.open();

            RecordRow created = context.service().insert(Map.of(
                "code", "ABC",
                "description", "Prioridad alta"));
            assertEquals("ABC", created.id());

            Map<String, Object> changes = new LinkedHashMap<>();
            changes.put("description", "Prioridad media");
            assertTrue(context.service().update("ABC", changes));
            assertEquals("Prioridad media", context.service().findAll().get(0).display("description"));

            assertTrue(context.service().delete("ABC"));
            assertEquals(0, context.service().count());
        }
    }

    @Test
    void laIntrospeccionOcurreAlAbrirElContexto() throws Exception {
        Path database = tempDir.resolve("lazy.db");
        execute(database, "CREATE TABLE items (id INTEGER PRIMARY KEY, name TEXT NOT NULL)");

        try (ConfigConnectionProvider provider = new ConfigConnectionProvider(
                "jdbc:sqlite:" + database.toAbsolutePath(), null, null, 10, null, "sqlite")) {
            MapEntityDescriptor descriptor = new MapEntityDescriptor(provider, "items");
            assertThrows(IllegalStateException.class, () -> descriptor.entityMapping());
            assertThrows(IllegalStateException.class, () -> descriptor.recordDefinition());

            DescriptorContext context =
                new DescriptorContext("items", provider, "sqlite", descriptor, false);
            assertThrows(IllegalStateException.class, () -> descriptor.entityMapping());

            context.open();
            assertEquals("Item", descriptor.recordDefinition().entityName());
            assertEquals(List.of("id", "name"),
                descriptor.recordDefinition().fields().stream()
                    .map(FieldDefinition::property).toList());
            context.close();
        }
    }

    private static void execute(Path database, String sql) throws SQLException {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database);
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
