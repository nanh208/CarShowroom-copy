package com.ares.shop.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "password_reset_token")
public class PasswordResetToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false)
    public String email;

    @Column(nullable = false, length = 12)
    public String code;

    @Column(nullable = false)
    public LocalDateTime expiresAt;

    public boolean used = false;

    public LocalDateTime createdAt = LocalDateTime.now();
}
