package com.ares.shop.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "bot_message_logs")
public class BotMessageLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, length = 24)
    public String platform; // TELEGRAM, DISCORD, ZALO

    @Column(nullable = false, length = 16)
    public String direction; // IN, OUT, BROADCAST

    @Column(length = 24)
    public String actorRole; // CUSTOMER, ADMIN, SYSTEM

    @Column(length = 128)
    public String chatId;

    @Column(length = 128)
    public String externalUserId;

    @Column(length = 160)
    public String senderName;

    @Column(length = 4000)
    public String messageText;

    @Column(length = 120)
    public String actionTaken;

    public LocalDateTime createdAt = LocalDateTime.now();
}
