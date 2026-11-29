package com.ares.shop.repo;

import com.ares.shop.model.BotChannelLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BotChannelLinkRepo extends JpaRepository<BotChannelLink, Long> {
    Optional<BotChannelLink> findByPlatformIgnoreCaseAndExternalUserId(String platform, String externalUserId);
    List<BotChannelLink> findByUserIdOrderByLinkedAtDesc(Long userId);
    List<BotChannelLink> findAllByOrderByLinkedAtDesc();
}
