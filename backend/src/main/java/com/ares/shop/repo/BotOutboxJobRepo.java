package com.ares.shop.repo;

import com.ares.shop.model.BotOutboxJob;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface BotOutboxJobRepo extends JpaRepository<BotOutboxJob, Long> {
    List<BotOutboxJob> findTop50ByStatusAndNextRetryAtLessThanEqualOrderByIdAsc(String status, LocalDateTime now);
    List<BotOutboxJob> findTop100ByOrderByCreatedAtDesc();
    long countByStatus(String status);
}
