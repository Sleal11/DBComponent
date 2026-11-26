package com.dbcomponent.demo;

import com.dbcomponent.core.ConfiguredDataContextProvider;
import com.dbcomponent.core.DataContext;
import com.dbcomponent.demo.pets.PetMapping;
import com.dbcomponent.record.EntityDescriptor;
import com.dbcomponent.record.RecordRow;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifica que cada perfil tiene su propio dominio: dos bases pueden usar
 * entidades distintas sin que una sepa nada de la otra.
 */
class ContextIndependenceTest {

    @Test
    void cadaPerfilTieneSuPropioDominioYEsquema() {
        Properties props = new Properties();
        props.setProperty("db.active", "students");
        props.setProperty("db.profiles.students.url", "jdbc:sqlite::memory:");
        props.setProperty("db.profiles.students.entity", "students");
        props.setProperty("db.profiles.students.createSchema", "true");
        props.setProperty("db.profiles.pets.url", "jdbc:sqlite::memory:");
        props.setProperty("db.profiles.pets.entity", "pets");
        props.setProperty("db.profiles.pets.createSchema", "true");

        try (ConfiguredDataContextProvider contexts =
                 new ConfiguredDataContextProvider(props, descriptors(), null)) {

            assertEquals(2, contexts.names().size());
            DataContext students = contexts.get("students");
            DataContext pets = contexts.get("pets");

            students.open();
            pets.open();

            assertEquals("Estudiante", students.service().definition().entityName());
            assertEquals("Mascota", pets.service().definition().entityName());

            RecordRow student = students.service().insert(Map.of(
                "first_name", "Ada",
                "last_name", "Lovelace",
                "id_card", "CI-ADA",
                "email", "ada@example.com",
                "career", "Computación"));
            RecordRow pet = pets.service().insert(Map.of(
                "name", "Luna",
                "species", "Gato",
                "age", "3",
                "owner", "Ada"));

            assertNotNull(student.id());
            assertNotNull(pet.id());
            assertEquals(1, students.service().count());
            assertEquals(1, pets.service().count());
            assertEquals(1, students.service().findAll().size());
            assertEquals(1, pets.service().findAll().size());
            assertEquals("Ada", students.service().findAll().get(0).display("first_name"));
            assertEquals("Luna", pets.service().findAll().get(0).display("name"));
        }
    }

    @Test
    void laConfiguracionPlanaTambienPuedeUsarOtroDominio() {
        Properties props = new Properties();
        props.setProperty("db.url", "jdbc:sqlite::memory:");
        props.setProperty("db.profiles.postgres.entity", "students");
        props.setProperty("db.profiles.postgres.createSchema", "true");
        props.setProperty("db.profiles.sqlite.url", "jdbc:sqlite::memory:");
        props.setProperty("db.profiles.sqlite.entity", PetMapping.class.getName());
        props.setProperty("db.profiles.sqlite.createSchema", "true");

        try (ConfiguredDataContextProvider contexts =
                 new ConfiguredDataContextProvider(props, descriptors(), "sqlite")) {

            assertEquals("sqlite", contexts.activeName());
            assertEquals("Mascota", contexts.get("sqlite").service().definition().entityName());
            assertEquals("Estudiante", contexts.get("postgres").service().definition().entityName());

            contexts.get("sqlite").open();
            contexts.get("postgres").open();
            assertEquals(0, contexts.get("sqlite").service().count());
            assertEquals(0, contexts.get("postgres").service().count());
        }
    }

    @Test
    void elDescriptorSeResuelvePorNombreDeClaseSinRegistroPrevio() {
        Properties props = new Properties();
        props.setProperty("db.profiles.mascotas.url", "jdbc:sqlite::memory:");
        props.setProperty("db.profiles.mascotas.entity", PetMapping.class.getName());
        props.setProperty("db.profiles.mascotas.createSchema", "true");

        try (ConfiguredDataContextProvider contexts =
                 new ConfiguredDataContextProvider(props, Map.of(), null)) {

            DataContext context = contexts.get("mascotas");
            context.open();
            assertEquals("Mascota", context.service().definition().entityName());
        }
    }

    private static Map<String, EntityDescriptor> descriptors() {
        Map<String, EntityDescriptor> descriptors = new LinkedHashMap<>();
        descriptors.put("students", new StudentMapping());
        descriptors.put("pets", new PetMapping());
        return descriptors;
    }
}
