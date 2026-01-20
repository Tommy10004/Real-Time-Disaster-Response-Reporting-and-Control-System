package org.rrc.disaster_response_system.entity;

import jakarta.persistence.*;

@Entity
public class Responder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fullName;
    private String role;
    private String phone;
    private String region;
    private boolean available = true;

    public Responder() {}

    public Responder(String fullName, String role, String phone, String region, boolean available) {
        this.fullName = fullName;
        this.role = role;
        this.phone = phone;
        this.region = region;
        this.available = available;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
}