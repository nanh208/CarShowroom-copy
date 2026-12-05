package com.ares.shop.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "bot_outbox_jobs")
public class BotOutboxJob {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 24)
    public String platform;

    @Column(nullable = false, length = 128)
    public String chatId;

    @Column(length = 24)
    public String actorRole;

    @Column(length = 64)
    public String kind;

    @Column(length = 4000)
    public String text;

    @Column(length = 2000)
    public String buttonsJson;

    @Column(length = 500)
    public String imageUrl;

    @Column(nullable = false, length = 16)
    public String status = "PENDING"; // PENDING, SENT, FAILED

    public int attempts = 0;

    public int maxAttempts = 3;

    public LocalDateTime nextRetryAt = LocalDateTime.now();

    @Column(length = 500)
    public String lastError;

    public LocalDateTime createdAt = LocalDateTime.now();

    public LocalDateTime sentAt;
}
