package com.ares.shop.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "workshop_bookings")
public class WorkshopBooking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 32) public String code;
    public Long userId;
    @Column(nullable = false, length = 120) public String customerName;
    @Column(nullable = false, length = 32) public String phone;
    @Column(nullable = false, length = 200) public String modelName;
    @Column(length = 40) public String serviceType = "MAINTENANCE"; // MAINTENANCE | UPGRADE_BRUSHLESS | CUSTOM_PAINT | REPAIR | AUTHENTICATION
    public LocalDate preferredDate;
    @Column(length = 40) public String preferredSlot;
    @Column(length = 1500) public String notes;
    public long estimatedCost;
    public long finalCost;
    @Column(length = 32) public String status = "BOOKED"; // BOOKED | INSPECTING | REPAIRING | READY | COMPLETED | CANCELLED
    @Column(length = 1500) public String technicianNote;
    public LocalDateTime createdAt = LocalDateTime.now();
    public LocalDateTime updatedAt = LocalDateTime.now();
}
