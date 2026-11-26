package com.dbcomponent.model;

public class Student {

    private int    id;          // Autogenerado por PostgreSQL (SERIAL)
    private String firstName;   // Nombre
    private String lastName;    // Apellido
    private String idCard;      // Cédula o número de identificación
    private String email;       // Correo electrónico
    private String career;      // Carrera universitaria

    public Student(int id, String firstName, String lastName,
                   String idCard, String email, String career) {
        this.id        = id;
        this.firstName = firstName;
        this.lastName  = lastName;
        this.idCard    = idCard;
        this.email     = email;
        this.career    = career;
    }

    public Student(String firstName, String lastName,
                   String idCard, String email, String career) {
        this(0, firstName, lastName, idCard, email, career);
    }

    public Student() {
        this(0, "", "", "", "", "");
    }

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

    public String getFullName() {
        return firstName + " " + lastName;
    }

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
