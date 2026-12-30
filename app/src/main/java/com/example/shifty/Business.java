package com.example.shifty;

import java.util.ArrayList;
import java.util.List;

public class Business {
    private String id;
    private String managerId;
    private String name;
    private double latitude;
    private double longitude;
    private List<String> employeeIds;

    public Business() {
        // Required for Firebase calls
    }

    public Business(String id, String managerId, String name, double latitude, double longitude, List<String> employeeIds) {
        this.id = id;
        this.managerId = managerId;
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.employeeIds = employeeIds != null ? employeeIds : new ArrayList<>();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getManagerId() {
        return managerId;
    }

    public void setManagerId(String managerId) {
        this.managerId = managerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public List<String> getEmployeeIds() {
        return employeeIds;
    }

    public void setEmployeeIds(List<String> employeeIds) {
        this.employeeIds = employeeIds;
    }
}