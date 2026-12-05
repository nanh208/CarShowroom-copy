package com.ares.shop.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "bot_channel_links", uniqueConstraints = {
        @UniqueConstraint(name = "uk_bot_link_platform_user", columnNames = {"platform", "externalUserId"})
})
public class BotChannelLink {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 24)
    public String platform; // TELEGRAM, DISCORD, ZALO

    @Column(nullable = false, length = 128)
    public String externalUserId;

    @Column(nullable = false, length = 128)
    public String chatId;

    @Column(length = 160)
    public String externalName;

    @JsonIgnoreProperties({"password"})
    @ManyToOne(fetch = FetchType.EAGER)
    public User user;

    public Boolean notifyOrders = true;
    public Boolean notifyAuctions = true;
    public Boolean notifyAlerts = true;

    public LocalDateTime linkedAt = LocalDateTime.now();
}
