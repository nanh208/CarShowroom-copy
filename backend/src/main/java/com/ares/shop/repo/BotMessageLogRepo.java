package com.ares.shop.repo;

import com.ares.shop.model.BotMessageLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BotMessageLogRepo extends JpaRepository<BotMessageLog, Long> {
    List<BotMessageLog> findTop100ByOrderByCreatedAtDesc();
}
