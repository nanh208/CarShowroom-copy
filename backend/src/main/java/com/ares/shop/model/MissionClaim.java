package com.ares.shop.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "mission_claims", uniqueConstraints = @UniqueConstraint(columnNames = {"userId", "missionCode"}))
public class MissionClaim {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long userId;
    @Column(nullable = false, length = 64) public String missionCode;
    public int rewardPoints;
    @Column(length = 120) public String badgeTitle;
    public LocalDateTime claimedAt = LocalDateTime.now();
}
