package com.jusiann.pawbook.model;

public class Pet {
    public final long id;
    public final String name;
    public final Species species;
    public final String breed;
    public final String birthDate;
    public final double weight;
    public final String note;

    public Pet(long id, String name, Species species, String breed, String birthDate, double weight, String note) {
        this.id = id;
        this.name = name;
        this.species = species;
        this.breed = breed;
        this.birthDate = birthDate;
        this.weight = weight;
        this.note = note;
    }
}
