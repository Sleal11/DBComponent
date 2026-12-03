package com.dbcomponent.datamodel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DataModelLoaderTest {

    @TempDir
    Path tempDir;

    @Test
    void loadsAndInterpretsYamlModel() throws Exception {
        Path yaml = tempDir.resolve("Model.yml");
        Files.writeString(yaml, """
            version: "1.0"
            database: demo
            entities:
              - name: items
                columns:
                  - name: id
                    type: INTEGER
                    primaryKey: true
                    autoIncrement: true
                    nullable: false
                  - name: name
                    type: TEXT
                    nullable: false
            """);

        DataModel model = DataModelLoader.fromPath(yaml);
        assertEquals("1.0", model.getVersion());
        assertEquals("demo", model.getDatabase());
        assertEquals(1, model.getEntities().size());
        assertEquals("items", model.getEntities().get(0).getName());
        assertEquals("id", model.getEntities().get(0).getColumns().get(0).getName());
        assertTrue(Boolean.TRUE.equals(model.getEntities().get(0).getColumns().get(0).getPrimaryKey()));
    }

    @Test
    void loadsResourceModel() {
        DataModel model = DataModelLoader.fromResource("Model.yml");
        assertNotNull(model);
        assertFalse(model.getEntities().isEmpty());
    }
}
