package com.ares.shop.repo;

import com.ares.shop.model.StaffAttendance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface StaffAttendanceRepo extends JpaRepository<StaffAttendance, Long> {
    List<StaffAttendance> findByStaffIdAndWorkDateOrderByCheckInAtDesc(Long staffId, LocalDate workDate);
    List<StaffAttendance> findByStaffIdAndWorkDateBetweenOrderByWorkDateDescCheckInAtDesc(Long staffId, LocalDate from, LocalDate to);
    List<StaffAttendance> findByWorkDateBetweenOrderByWorkDateDescCheckInAtDesc(LocalDate from, LocalDate to);
    List<StaffAttendance> findByWorkDateOrderByCheckInAtDesc(LocalDate workDate);
    boolean existsByStaffIdAndWorkDate(Long staffId, LocalDate workDate);
}
