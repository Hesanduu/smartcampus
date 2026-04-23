package com.smartcampus.resource;

import com.smartcampus.model.Room;
import com.smartcampus.model.Sensor;
import com.smartcampus.model.SensorReading;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared in-memory data store.
 * Uses static maps so data persists across requests (singleton-like).
 * In JAX-RS, resource classes are instantiated per-request by default,
 * so state MUST be stored statically or in a singleton to avoid data loss.
 */
public class DataStore {

    // Using LinkedHashMap to preserve insertion order for predictable GET responses
    public static final Map<String, Room> rooms = new LinkedHashMap<>();
    public static final Map<String, Sensor> sensors = new LinkedHashMap<>();
    public static final Map<String, List<SensorReading>> sensorReadings = new LinkedHashMap<>();

    // Seed with some sample data
    static {
        Room r1 = new Room("LIB-301", "Library Quiet Study", 50);
        Room r2 = new Room("LAB-101", "Computer Lab", 30);
        Room r3 = new Room("HALL-A", "Main Hall", 200);
        rooms.put(r1.getId(), r1);
        rooms.put(r2.getId(), r2);
        rooms.put(r3.getId(), r3);

        Sensor s1 = new Sensor("TEMP-001", "Temperature", "ACTIVE", 22.5, "LIB-301");
        Sensor s2 = new Sensor("CO2-001", "CO2", "ACTIVE", 410.0, "LAB-101");
        Sensor s3 = new Sensor("OCC-001", "Occupancy", "MAINTENANCE", 0.0, "LAB-101");
        sensors.put(s1.getId(), s1);
        sensors.put(s2.getId(), s2);
        sensors.put(s3.getId(), s3);

        // Link sensors to rooms
        r1.getSensorIds().add(s1.getId());
        r2.getSensorIds().add(s2.getId());
        r2.getSensorIds().add(s3.getId());

        // Seed a reading for TEMP-001
        sensorReadings.put("TEMP-001", new ArrayList<>());
        sensorReadings.get("TEMP-001").add(new SensorReading(22.5));

        sensorReadings.put("CO2-001", new ArrayList<>());
        sensorReadings.get("CO2-001").add(new SensorReading(410.0));

        sensorReadings.put("OCC-001", new ArrayList<>());
    }
}
