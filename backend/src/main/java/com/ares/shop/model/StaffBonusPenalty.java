package com.ares.shop.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "staff_bonus_penalty")
public class StaffBonusPenalty {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long staffId;
    public String staffName;
    /** Kỳ lương YYYY-MM. */
    public String periodMonth;

    /** BONUS hoặc PENALTY. */
    public String kind = "BONUS";
    /** SPOT_BONUS, KPI_BONUS, ATTENDANCE_BONUS, ALLOWANCE, HOLIDAY_BONUS, LATE_PENALTY, RULE_PENALTY, OTHER. */
    public String category = "SPOT_BONUS";

    public long amount = 0L;
    @Column(length = 1000)
    public String reason;

    public String createdBy;
    public LocalDateTime createdAt = LocalDateTime.now();
}
