package com.dbcomponent.component;

import com.dbcomponent.database.DatabaseConnection;
import com.dbcomponent.model.Student;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DBComponent {

    // Consultas SQL como constantes: fáciles de localizar y modificar
    private static final String SQL_INSERT =
        "INSERT INTO students (first_name, last_name, id_card, email, career) " +
        "VALUES (?, ?, ?, ?, ?)";

    private static final String SQL_FIND_ALL =
        "SELECT id, first_name, last_name, id_card, email, career " +
        "FROM students ORDER BY last_name, first_name";

    private static final String SQL_FIND_BY_ID =
        "SELECT id, first_name, last_name, id_card, email, career " +
        "FROM students WHERE id = ?";

    private static final String SQL_UPDATE =
        "UPDATE students SET first_name=?, last_name=?, id_card=?, email=?, career=? " +
        "WHERE id=?";

    private static final String SQL_DELETE =
        "DELETE FROM students WHERE id=?";

    private static final String SQL_COUNT =
        "SELECT COUNT(*) FROM students";

    // La conexión a base de datos que usa este componente
    private final DatabaseConnection databaseConnection;

    public DBComponent() {
        this.databaseConnection = new DatabaseConnection();
    }

    public void connect() throws SQLException {
        databaseConnection.getConnection();
    }

    
    public void disconnect() throws SQLException {
        databaseConnection.closeConnection();
    }

    public boolean isConnected() {
        return databaseConnection.isConnected();
    }

    public String getConnectionInfo() {
        return databaseConnection.getUrl();
    }

    // ACOPLADO
    
    public Student insert(Student student) throws SQLException {
        Connection conn = databaseConnection.getConnection();

        try (PreparedStatement stmt = conn.prepareStatement(
                SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {

            // Asignar los parámetros en el orden de los '?' en SQL_INSERT
            stmt.setString(1, student.getFirstName());
            stmt.setString(2, student.getLastName());
            stmt.setString(3, student.getIdCard());
            stmt.setString(4, student.getEmail());
            stmt.setString(5, student.getCareer());

            stmt.executeUpdate();

            // Recuperar el ID autogenerado y asignarlo al objeto Student
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    student.setId(generatedKeys.getInt(1));
                }
            }
        }

        return student;
    }

    public List<Student> findAll() throws SQLException {
        Connection conn = databaseConnection.getConnection();
        List<Student> students = new ArrayList<>();

        // try-with-resources cierra stmt y rs automáticamente al salir del bloque
        try (PreparedStatement stmt = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                students.add(mapResultSetToStudent(rs));
            }
        }

        return students;
    }

    public Student findById(int id) throws SQLException {
        Connection conn = databaseConnection.getConnection();

        try (PreparedStatement stmt = conn.prepareStatement(SQL_FIND_BY_ID)) {
            stmt.setInt(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToStudent(rs);
                }
            }
        }

        return null; // No encontrado
    }

    public boolean update(Student student) throws SQLException {
        Connection conn = databaseConnection.getConnection();

        try (PreparedStatement stmt = conn.prepareStatement(SQL_UPDATE)) {
            stmt.setString(1, student.getFirstName());
            stmt.setString(2, student.getLastName());
            stmt.setString(3, student.getIdCard());
            stmt.setString(4, student.getEmail());
            stmt.setString(5, student.getCareer());
            stmt.setInt(6, student.getId());    // Condición WHERE id=?

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        Connection conn = databaseConnection.getConnection();

        try (PreparedStatement stmt = conn.prepareStatement(SQL_DELETE)) {
            stmt.setInt(1, id);

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        }
    }

    public int count() throws SQLException {
        Connection conn = databaseConnection.getConnection();

        try (PreparedStatement stmt = conn.prepareStatement(SQL_COUNT);
             ResultSet rs = stmt.executeQuery()) {

            if (rs.next()) {
                return rs.getInt(1);
            }
        }

        return 0;
    }

    private Student mapResultSetToStudent(ResultSet rs) throws SQLException {
        return new Student(
            rs.getInt("id"),
            rs.getString("first_name"),
            rs.getString("last_name"),
            rs.getString("id_card"),
            rs.getString("email"),
            rs.getString("career")
        );
    }
}
