package com.ares.shop.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "staff_payrolls")
public class StaffPayroll {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(unique = true)
    public String code;

    public String periodMonth;
    public Long staffId;
    public String staffName;
    public String staffCode;
    public String department;
    public String role;

    public int standardDays = 26;
    public double workedDays = 0.0;
    public double workedHours = 0.0;
    public double overtimeHours = 0.0;
    public int lateCount = 0;
    public int lateMinutes = 0;

    public long monthlySales = 0L;
    public long salesTarget = 0L;

    public long baseSalaryConfig = 0L;
    public long proratedBaseSalary = 0L;
    public long overtimePay = 0L;
    public long allowanceAmount = 0L;

    public long attendanceBonus = 0L;
    public long kpiBonus = 0L;
    public long commissionAmount = 0L;
    public long manualBonus = 0L;

    public long latePenalty = 0L;
    public long manualPenalty = 0L;
    public long debtDeduction = 0L;
    public long netSalary = 0L;

    /** DRAFT, CONFIRMED, PAID. */
    public String status = "CONFIRMED";
    public String paymentMethod;
    public LocalDateTime paidAt;
    public String paidBy;

    @Column(length = 1000)
    public String note;
    public LocalDateTime createdAt = LocalDateTime.now();
}
