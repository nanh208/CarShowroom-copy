package com.ares.shop.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "staff_attendance")
public class StaffAttendance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long staffId;
    public String staffName;
    public String staffCode;
    public String role;

    public LocalDate workDate;
    /** Ca làm việc: FULL_DAY (08:00-17:30), MORNING (08:00-12:00), AFTERNOON (13:00-17:30), EVENING (17:30-22:00). */
    public String shiftType = "FULL_DAY";
    /** Khu vực trực: SHOWROOM, WAREHOUSE, ONLINE_SUPPORT. */
    public String workMode = "SHOWROOM";

    public LocalDateTime checkInAt;
    public LocalDateTime checkOutAt;

    public Integer workedMinutes = 0;
    public Integer overtimeMinutes = 0;
    public Integer lateMinutes = 0;
    public Integer earlyLeaveMinutes = 0;
    public Double workUnits = 0.0;

    /** Trạng thái: OPEN, COMPLETED, LATE, PAID_LEAVE, ABSENT. */
    public String status = "OPEN";

    public String checkInIp;
    @Column(length = 500)
    public String note;
    @Column(length = 500)
    public String checkoutNote;
    public String adjustedBy;

    public LocalDateTime createdAt = LocalDateTime.now();
}
