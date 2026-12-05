package com.ares.shop.repo;

import com.ares.shop.model.StaffBonusPenalty;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StaffBonusPenaltyRepo extends JpaRepository<StaffBonusPenalty, Long> {
    List<StaffBonusPenalty> findByPeriodMonthOrderByCreatedAtDesc(String periodMonth);
    List<StaffBonusPenalty> findByStaffIdAndPeriodMonthOrderByCreatedAtDesc(Long staffId, String periodMonth);
}
