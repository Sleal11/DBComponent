package com.dbcomponent.demo.pets;

/** Modelo de otro dominio, sin ninguna relación con Student. */
public class Pet {

    private int id;
    private String name;
    private String species;
    private int age;
    private String owner;

    public Pet() {
        this(0, "", "", 0, "");
    }

    public Pet(int id, String name, String species, int age, String owner) {
        this.id = id;
        this.name = name;
        this.species = species;
        this.age = age;
        this.owner = owner;
    }

    public Pet(String name, String species, int age, String owner) {
        this(0, name, species, age, owner);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSpecies() {
        return species;
    }

    public void setSpecies(String species) {
        this.species = species;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    @Override
    public String toString() {
        return "Pet{id=" + id + ", name='" + name + "', species='" + species
            + "', age=" + age + ", owner='" + owner + "'}";
    }
}
