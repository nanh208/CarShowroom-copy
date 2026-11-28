package com.ares.shop.repo;

import com.ares.shop.model.RcCustomBuild;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RcCustomBuildRepo extends JpaRepository<RcCustomBuild, Long> {
    List<RcCustomBuild> findByIsPublicTrueOrderByCreatedAtDesc();
    List<RcCustomBuild> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<RcCustomBuild> findByShareCodeIgnoreCase(String shareCode);
}
