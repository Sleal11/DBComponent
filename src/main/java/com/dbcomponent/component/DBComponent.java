package com.dbcomponent.component;

import com.dbcomponent.database.DatabaseConnection;
import com.dbcomponent.model.Student;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DBComponent — Componente reutilizable de acceso a base de datos.
 *
 * Este es el núcleo del proyecto. Encapsula todas las operaciones
 * CRUD (Create, Read, Update, Delete) para la entidad Student,
 * usando JDBC con PreparedStatement y try-with-resources.
 *
 * PRINCIPIOS DE DISEÑO:
 * - Es completamente independiente de la interfaz gráfica.
 * - Recibe y devuelve objetos Student (modelo), nunca ResultSet en bruto.
 * - Usa PreparedStatement para prevenir inyección SQL.
 * - Usa try-with-resources para cerrar recursos automáticamente.
 * - Propaga las excepciones hacia arriba para que la UI decida cómo mostrarlas.
 *
 * REUTILIZACIÓN:
 * Para usar este componente en otra aplicación Java, solo necesitas:
 * 1. Incluir este archivo y DatabaseConnection.java
 * 2. Adaptar las consultas SQL a tu tabla
 * 3. Adaptar el modelo (en este caso, Student)
 *
 * Uso típico:
 *   DBComponent component = new DBComponent();
 *   component.connect();
 *   List<Student> lista = component.findAll();
 *   component.disconnect();
 */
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

    // =========================================================================
    //  CONSTRUCTOR Y CICLO DE VIDA DE LA CONEXIÓN
    // =========================================================================

    /**
     * Constructor: crea el componente inicializando la conexión.
     * No conecta automáticamente; debes llamar a connect() explícitamente.
     */
    public DBComponent() {
        this.databaseConnection = new DatabaseConnection();
    }

    /**
     * Establece la conexión con la base de datos PostgreSQL.
     *
     * Debe llamarse antes de cualquier operación CRUD.
     *
     * @throws SQLException si no se puede establecer la conexión
     */
    public void connect() throws SQLException {
        databaseConnection.getConnection();
    }

    /**
     * Cierra la conexión con la base de datos de forma segura.
     *
     * Debe llamarse cuando la aplicación termine o ya no necesite el componente.
     *
     * @throws SQLException si ocurre un error al cerrar la conexión
     */
    public void disconnect() throws SQLException {
        databaseConnection.closeConnection();
    }

    /**
     * Verifica si el componente tiene una conexión activa con la base de datos.
     *
     * @return true si la conexión está activa, false en caso contrario
     */
    public boolean isConnected() {
        return databaseConnection.isConnected();
    }

    /**
     * Retorna la URL de conexión configurada (sin contraseña).
     * Útil para mostrar el estado de conexión en la interfaz.
     */
    public String getConnectionInfo() {
        return databaseConnection.getUrl();
    }

    // =========================================================================
    //  OPERACIONES CRUD
    // =========================================================================

    /**
     * INSERT — Inserta un nuevo estudiante en la base de datos.
     *
     * Usa PreparedStatement con RETURN_GENERATED_KEYS para recuperar
     * el ID autogenerado por PostgreSQL (SERIAL) y asignarlo al objeto.
     *
     * @param student Objeto Student con los datos a insertar (id se ignora)
     * @return El mismo objeto Student con el id asignado por la base de datos
     * @throws SQLException si ocurre un error en la inserción
     */
    public Student insert(Student student) throws SQLException {
        Connection conn = databaseConnection.getConnection();

        // RETURN_GENERATED_KEYS indica al driver que devuelva el ID generado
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

    /**
     * SELECT ALL — Recupera todos los estudiantes de la base de datos.
     *
     * El resultado viene ordenado por apellido y luego por nombre.
     * Convierte cada fila del ResultSet en un objeto Student.
     *
     * @return Lista de objetos Student (vacía si no hay registros)
     * @throws SQLException si ocurre un error en la consulta
     */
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

    /**
     * SELECT BY ID — Busca un estudiante por su ID.
     *
     * @param id Identificador único del estudiante
     * @return El objeto Student encontrado, o null si no existe
     * @throws SQLException si ocurre un error en la consulta
     */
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

    /**
     * UPDATE — Actualiza los datos de un estudiante existente.
     *
     * Identifica al estudiante por su id. Todos los demás campos
     * se sobreescriben con los valores del objeto recibido.
     *
     * @param student Objeto Student con los datos actualizados (debe tener id)
     * @return true si la actualización afectó al menos una fila, false si no encontró el id
     * @throws SQLException si ocurre un error en la actualización
     */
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

    /**
     * DELETE — Elimina un estudiante de la base de datos por su ID.
     *
     * @param id Identificador único del estudiante a eliminar
     * @return true si se eliminó el estudiante, false si no existía
     * @throws SQLException si ocurre un error en la eliminación
     */
    public boolean delete(int id) throws SQLException {
        Connection conn = databaseConnection.getConnection();

        try (PreparedStatement stmt = conn.prepareStatement(SQL_DELETE)) {
            stmt.setInt(1, id);

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        }
    }

    /**
     * COUNT — Retorna el número total de estudiantes registrados.
     *
     * Útil para estadísticas o validaciones en la interfaz.
     *
     * @return Número de filas en la tabla students
     * @throws SQLException si ocurre un error en la consulta
     */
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

    // =========================================================================
    //  MÉTODOS AUXILIARES PRIVADOS
    // =========================================================================

    /**
     * Convierte una fila del ResultSet en un objeto Student.
     *
     * Este método centraliza el mapeo de columnas SQL a campos Java.
     * Si la estructura de la tabla cambia, solo se modifica aquí.
     *
     * @param rs ResultSet posicionado en una fila válida
     * @return Objeto Student con los datos de esa fila
     * @throws SQLException si ocurre un error al leer las columnas
     */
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
