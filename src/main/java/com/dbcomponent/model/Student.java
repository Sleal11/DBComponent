package com.dbcomponent.model;

/**
 * Student — Modelo de datos del estudiante.
 *
 * Es un POJO (Plain Old Java Object): una clase simple que solo
 * contiene datos y métodos de acceso (getters y setters).
 *
 * No tiene lógica de negocio ni acceso a base de datos.
 * Su única responsabilidad es transportar datos entre las capas
 * del sistema: desde el DBComponent hasta la interfaz gráfica.
 *
 * Corresponde a una fila de la tabla 'students' en PostgreSQL.
 */
public class Student {

    private int    id;          // Autogenerado por PostgreSQL (SERIAL)
    private String firstName;   // Nombre
    private String lastName;    // Apellido
    private String idCard;      // Cédula o número de identificación
    private String email;       // Correo electrónico
    private String career;      // Carrera universitaria

    // =========================================================================
    //  CONSTRUCTORES
    // =========================================================================

    /**
     * Constructor completo: usado al recuperar estudiantes de la base de datos.
     * Incluye el id asignado por PostgreSQL.
     */
    public Student(int id, String firstName, String lastName,
                   String idCard, String email, String career) {
        this.id        = id;
        this.firstName = firstName;
        this.lastName  = lastName;
        this.idCard    = idCard;
        this.email     = email;
        this.career    = career;
    }

    /**
     * Constructor sin id: usado al crear un estudiante nuevo antes de insertarlo.
     * El id lo asigna PostgreSQL al ejecutar el INSERT.
     */
    public Student(String firstName, String lastName,
                   String idCard, String email, String career) {
        this(0, firstName, lastName, idCard, email, career);
    }

    /**
     * Constructor vacío: útil para crear un objeto y luego asignar
     * cada campo individualmente con los setters.
     */
    public Student() {
        this(0, "", "", "", "", "");
    }

    // =========================================================================
    //  GETTERS Y SETTERS
    // =========================================================================

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getIdCard() {
        return idCard;
    }

    public void setIdCard(String idCard) {
        this.idCard = idCard;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCareer() {
        return career;
    }

    public void setCareer(String career) {
        this.career = career;
    }

    /**
     * Retorna el nombre completo del estudiante (nombre + apellido).
     * Conveniente para mostrar en la interfaz.
     */
    public String getFullName() {
        return firstName + " " + lastName;
    }

    /**
     * Representación en texto del objeto.
     * Útil para depuración con System.out.println(student).
     */
    @Override
    public String toString() {
        return "Student{" +
               "id=" + id +
               ", firstName='" + firstName + '\'' +
               ", lastName='" + lastName + '\'' +
               ", idCard='" + idCard + '\'' +
               ", email='" + email + '\'' +
               ", career='" + career + '\'' +
               '}';
    }
}
