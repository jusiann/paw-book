package com.jusiann.pawbook.model;

public class Vet implements Comparable<Vet> {
    public final String name;
    public final String address;
    public final double latitude;
    public final double longitude;
    public final float distanceMeters;

    public Vet(String name, String address, double latitude, double longitude, float distanceMeters) {
        this.name = name;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.distanceMeters = distanceMeters;
    }

    @Override
    public int compareTo(Vet other) {
        return Float.compare(distanceMeters, other.distanceMeters);
    }
}
