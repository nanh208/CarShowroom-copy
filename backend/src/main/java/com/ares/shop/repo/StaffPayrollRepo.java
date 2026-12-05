package com.ares.shop.repo;

import com.ares.shop.model.StaffPayroll;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StaffPayrollRepo extends JpaRepository<StaffPayroll, Long> {
    List<StaffPayroll> findByPeriodMonthOrderByStaffIdAsc(String periodMonth);
    Optional<StaffPayroll> findByStaffIdAndPeriodMonth(Long staffId, String periodMonth);
    List<StaffPayroll> findByStaffIdOrderByPeriodMonthDesc(Long staffId);
}
