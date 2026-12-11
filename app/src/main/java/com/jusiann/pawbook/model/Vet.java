package com.jusiann.pawbook.model;

public class Vet implements Comparable<Vet> {
    private final String name;
    private final String address;
    private final double latitude;
    private final double longitude;
    private final float distanceMeters;

    public Vet(String name, String address, double latitude, double longitude, float distanceMeters) {
        this.name = name;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.distanceMeters = distanceMeters;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public float getDistanceMeters() {
        return distanceMeters;
    }

    @Override
    public int compareTo(Vet other) {
        return Float.compare(distanceMeters, other.distanceMeters);
    }

    @Override
    public String toString() {
        return name + " (" + Math.round(distanceMeters) + " m)";
    }
}
