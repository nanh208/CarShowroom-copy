package com.ares.shop.repo;

import com.ares.shop.model.MissionClaim;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MissionClaimRepo extends JpaRepository<MissionClaim, Long> {
    List<MissionClaim> findByUserIdOrderByClaimedAtDesc(Long userId);
    boolean existsByUserIdAndMissionCode(Long userId, String missionCode);
}
