package com.dbcomponent.ui;

import com.dbcomponent.core.ConfiguredDataContextProvider;
import com.dbcomponent.record.RecordRow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

/** El controlador es independiente de Swing y usa consultas JSON sin mapping. */
class MainWindowControllerTest {

    @TempDir
    Path tempDir;

    @Test
    void validaYEjecutaCrudDelDominioActivo() throws Exception {
        Path db = tempDir.resolve("test.db");
        initStudents(db);
        Path queries = writeQueries();

        try (MainWindowController controller = new MainWindowController(new ConfiguredDataContextProvider(props(db, queries), null))) {
            controller.openActive();
            assertEquals("Estudiante", controller.definition().entityName());

            Map<String, Object> raw = new LinkedHashMap<>();
            raw.put("first_name", "Ada");
            raw.put("last_name", "Lovelace");
            raw.put("id_card", "CI-CTRL");
            raw.put("email", "ada@example.com");
            raw.put("career", "Computación");

            RecordRow created = controller.insert(controller.validated(raw));
            assertNotNull(created.id());
            assertEquals(1, controller.rows().size());

            raw.put("email", "correo-invalido");
            MainWindowController.ValidationException error = assertThrows(
                MainWindowController.ValidationException.class, () -> controller.validated(raw));
            assertEquals("El correo electrónico no tiene un formato válido.", error.getMessage());

            raw.put("email", "ada@example.com");
            assertTrue(controller.update(created.id(), controller.validated(raw)));
            assertTrue(controller.delete(created.id()));
            assertEquals(0, controller.rows().size());
        }
    }

    @Test
    void cambiarDeContextoCambiaDominioYDatos() throws Exception {
        Path db = tempDir.resolve("test2.db");
        initStudents(db);
        initPets(db);
        Path queries = writeQueries();

        try (MainWindowController controller = new MainWindowController(new ConfiguredDataContextProvider(props(db, queries), "students"))) {
            controller.openActive();
            assertEquals("Estudiante", controller.definition().entityName());

            controller.switchContext("pets");
            assertEquals("pets", controller.activeName());
            assertEquals("Mascota", controller.definition().entityName());
            assertEquals(0, controller.rows().size());

            Map<String, Object> pet = new LinkedHashMap<>();
            pet.put("name", "Luna");
            pet.put("species", "Gato");
            pet.put("age", "3");
            pet.put("owner", "Ada");

            assertNotNull(controller.insert(controller.validated(pet)).id());
            assertEquals(1, controller.rows().size());
            assertEquals("Luna", controller.rows().get(0).display("name"));
        }
    }

    private Properties props(Path db, Path queries) {
        String url = "jdbc:sqlite:" + db.toAbsolutePath();
        Properties props = new Properties();
        props.setProperty("db.active", "students");
        props.setProperty("db.queriesPath", queries.toAbsolutePath().toString());

        props.setProperty("db.profiles.students.url", url);
        props.setProperty("db.profiles.students.entityName", "Estudiante");
        props.setProperty("db.profiles.students.entityPlural", "Estudiantes");
        props.setProperty("db.profiles.students.key", "id");
        props.setProperty("db.profiles.students.keyAuto", "true");
        props.setProperty("db.profiles.students.fields",
            "id:integer:key:auto;first_name:string:required:max=100;last_name:string:required:max=100;id_card:string:required:max=20;email:string:required:email:max=150;career:string:required:max=120");
        props.setProperty("db.profiles.students.query.selectAll", "students.selectAll");
        props.setProperty("db.profiles.students.query.insert", "students.insert");
        props.setProperty("db.profiles.students.query.insert.params", "first_name,last_name,id_card,email,career");
        props.setProperty("db.profiles.students.query.update", "students.update");
        props.setProperty("db.profiles.students.query.update.params", "first_name,last_name,id_card,email,career,id");
        props.setProperty("db.profiles.students.query.delete", "students.delete");
        props.setProperty("db.profiles.students.query.delete.params", "id");
        props.setProperty("db.profiles.students.query.count", "students.count");

        props.setProperty("db.profiles.pets.url", url);
        props.setProperty("db.profiles.pets.entityName", "Mascota");
        props.setProperty("db.profiles.pets.entityPlural", "Mascotas");
        props.setProperty("db.profiles.pets.key", "id");
        props.setProperty("db.profiles.pets.keyAuto", "true");
        props.setProperty("db.profiles.pets.fields",
            "id:integer:key:auto;name:string:required:max=100;species:string:required:max=80;age:integer:required;owner:string:required:max=120");
        props.setProperty("db.profiles.pets.query.selectAll", "pets.selectAll");
        props.setProperty("db.profiles.pets.query.insert", "pets.insert");
        props.setProperty("db.profiles.pets.query.insert.params", "name,species,age,owner");
        props.setProperty("db.profiles.pets.query.update", "pets.update");
        props.setProperty("db.profiles.pets.query.update.params", "name,species,age,owner,id");
        props.setProperty("db.profiles.pets.query.delete", "pets.delete");
        props.setProperty("db.profiles.pets.query.delete.params", "id");
        props.setProperty("db.profiles.pets.query.count", "pets.count");
        return props;
    }

    private Path writeQueries() throws Exception {
        Path p = tempDir.resolve("Queries.json");
        Files.writeString(p, """
            {
              "students.selectAll": "SELECT id, first_name, last_name, id_card, email, career FROM students ORDER BY id",
              "students.insert": "INSERT INTO students(first_name,last_name,id_card,email,career) VALUES (?,?,?,?,?)",
              "students.update": "UPDATE students SET first_name=?,last_name=?,id_card=?,email=?,career=? WHERE id=?",
              "students.delete": "DELETE FROM students WHERE id=?",
              "students.count": "SELECT COUNT(*) AS total FROM students",
              "pets.selectAll": "SELECT id, name, species, age, owner FROM pets ORDER BY id",
              "pets.insert": "INSERT INTO pets(name,species,age,owner) VALUES (?,?,?,?)",
              "pets.update": "UPDATE pets SET name=?,species=?,age=?,owner=? WHERE id=?",
              "pets.delete": "DELETE FROM pets WHERE id=?",
              "pets.count": "SELECT COUNT(*) AS total FROM pets"
            }
            """);
        return p;
    }

    private static void initStudents(Path db) throws Exception {
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + db.toAbsolutePath());
             Statement s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS students (id INTEGER PRIMARY KEY AUTOINCREMENT, first_name TEXT NOT NULL, last_name TEXT NOT NULL, id_card TEXT NOT NULL UNIQUE, email TEXT NOT NULL, career TEXT NOT NULL)");
        }
    }

    private static void initPets(Path db) throws Exception {
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + db.toAbsolutePath());
             Statement s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS pets (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, species TEXT NOT NULL, age INTEGER NOT NULL, owner TEXT NOT NULL)");
        }
    }
}
