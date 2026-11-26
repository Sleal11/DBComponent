package com.dbcomponent.core;

import com.dbcomponent.demo.StudentMapping;
import com.dbcomponent.model.Student;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas del repositorio genérico contra SQLite en memoria (sin Postgres). */
class JdbcRepositoryTest {

    private ConfigConnectionProvider provider;
    private JdbcRepository<Student, Object> repository;

    @BeforeEach
    void setUp() throws SQLException {
        provider = ConfigConnectionProvider.fromUrl("jdbc:sqlite::memory:", null, null, 10);
        Dialect dialect = DialectResolver.resolve(provider, "sqlite");
        repository = new JdbcRepository<>(provider, StudentMapping.entity(), dialect);
        try (Statement stmt = provider.getConnection().createStatement()) {
            stmt.execute(repository.createTableSql());
        }
    }

    @AfterEach
    void tearDown() throws SQLException {
        provider.close();
    }

    @Test
    void crudCompletoConClaveGenerica() {
        Student saved = repository.insert(
            new Student("Ana", "Pérez", "CI-1", "ana@example.com", "Ingeniería"));

        assertNotNull(saved.getId());
        assertTrue(saved.getId() > 0);
        assertEquals(1, repository.count());

        List<Student> all = repository.findAll();
        assertEquals(1, all.size());
        assertEquals("Ana", all.get(0).getFirstName());

        assertTrue(repository.findById(saved.getId()).isPresent());
        assertTrue(repository.findById(999).isEmpty());

        saved.setCareer("Medicina");
        assertTrue(repository.update(saved));
        assertEquals("Medicina", repository.findById(saved.getId()).orElseThrow().getCareer());

        assertTrue(repository.delete(saved.getId()));
        assertEquals(0, repository.count());
    }

    @Test
    void violacionDeUnicidadSeTraduceAEcepcionTipada() {
        repository.insert(new Student("Ana", "Pérez", "CI-1", "ana@example.com", "Ingeniería"));

        DuplicateKeyException error = assertThrows(DuplicateKeyException.class,
            () -> repository.insert(new Student("Luis", "Gómez", "CI-1", "luis@example.com", "Derecho")));

        assertNotNull(error.getCause());
    }

    @Test
    void ddlSeGeneraDesdeLosMetadatosParaSqlite() {
        String ddl = repository.createTableSql();
        assertTrue(ddl.contains("AUTOINCREMENT"));
        assertTrue(ddl.contains("\"students\""));
        assertTrue(ddl.contains("VARCHAR(100)"));
        assertFalse(ddl.contains("SERIAL"));
    }
}
