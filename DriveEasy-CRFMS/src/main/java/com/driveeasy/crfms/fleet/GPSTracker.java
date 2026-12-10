package com.driveeasy.crfms.fleet;

import org.springframework.stereotype.Service;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Fleet Module helper from Assignment 3 (GPSTracker).
 */
@Service
public class GPSTracker {
    private final VehicleRepository vehicleRepository;

    public GPSTracker(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    public Map<String, Object> getLiveLocation(Long vehicleId) {
        Vehicle v = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new IllegalArgumentException("Vehicle not found"));
        Map<String, Object> loc = new LinkedHashMap<>();
        loc.put("vehicleId", v.getId());
        loc.put("plateNo", v.getPlateNo());
        loc.put("lat", v.getGpsLat());
        loc.put("lng", v.getGpsLng());
        loc.put("branchCity", v.getBranch() != null ? v.getBranch().getCity() : "Unknown");
        loc.put("status", v.getStatus());
        return loc;
    }
}
