package com.dbcomponent.ui;

import com.dbcomponent.core.ConfiguredDataContextProvider;
import com.dbcomponent.demo.StudentMapping;
import com.dbcomponent.demo.pets.PetMapping;
import com.dbcomponent.record.EntityDescriptor;
import com.dbcomponent.record.RecordRow;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

/** El controlador es independiente de Swing, de entidades concretas y del motor. */
class MainWindowControllerTest {

    @Test
    void validaYEjecutaCrudDelDominioActivo() {
        try (MainWindowController controller = new MainWindowController(contexts())) {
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
    void cambiarDeContextoCambiaDominioYDatos() {
        try (MainWindowController controller = new MainWindowController(contexts())) {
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

    private static ConfiguredDataContextProvider contexts() {
        Properties props = new Properties();
        props.setProperty("db.active", "students");
        props.setProperty("db.profiles.students.url", "jdbc:sqlite::memory:");
        props.setProperty("db.profiles.students.entity", "students");
        props.setProperty("db.profiles.students.createSchema", "true");
        props.setProperty("db.profiles.pets.url", "jdbc:sqlite::memory:");
        props.setProperty("db.profiles.pets.entity", "pets");
        props.setProperty("db.profiles.pets.createSchema", "true");

        Map<String, EntityDescriptor> descriptors = new LinkedHashMap<>();
        descriptors.put("students", new StudentMapping());
        descriptors.put("pets", new PetMapping());
        return new ConfiguredDataContextProvider(props, descriptors, null);
    }
}
