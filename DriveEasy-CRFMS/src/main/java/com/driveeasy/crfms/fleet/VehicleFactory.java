package com.driveeasy.crfms.fleet;

/**
 * Factory pattern for instantiating polymorphic Vehicle subclasses cleanly.
 */
public class VehicleFactory {
    public static Vehicle createByCategory(String category) {
        if (category == null) return new Economy();
        return switch (category.trim().toUpperCase()) {
            case "SEDAN" -> new Sedan();
            case "SUV" -> new SUV();
            case "LUXURY" -> new Luxury();
            case "VAN" -> new Van();
            default -> new Economy();
        };
    }
}
