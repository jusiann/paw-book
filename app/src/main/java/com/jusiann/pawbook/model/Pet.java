package com.jusiann.pawbook.model;

public class Pet extends Record {
    private final String name;
    private final Species species;
    private final String breed;
    private final String birthDate;
    private final double weight;
    private final String note;

    public Pet(long id, String name, Species species, String breed, String birthDate, double weight, String note) {
        super(id);
        this.name = name;
        this.species = species;
        this.breed = breed;
        this.birthDate = birthDate;
        this.weight = weight;
        this.note = note;
    }

    public String getName() {
        return name;
    }

    public Species getSpecies() {
        return species;
    }

    public String getBreed() {
        return breed;
    }

    public String getBirthDate() {
        return birthDate;
    }

    public double getWeight() {
        return weight;
    }

    public String getNote() {
        return note;
    }

    @Override
    public String toString() {
        return super.toString() + " " + name;
    }
}
