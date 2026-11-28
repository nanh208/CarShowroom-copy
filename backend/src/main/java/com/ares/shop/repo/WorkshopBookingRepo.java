package com.ares.shop.repo;

import com.ares.shop.model.WorkshopBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface WorkshopBookingRepo extends JpaRepository<WorkshopBooking, Long> {
    List<WorkshopBooking> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<WorkshopBooking> findAllByOrderByCreatedAtDesc();
    Optional<WorkshopBooking> findByCodeIgnoreCase(String code);
}
