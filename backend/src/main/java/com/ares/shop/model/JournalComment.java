package com.ares.shop.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Nationalized;
import java.time.LocalDateTime;

@Entity
@Table(name = "journal_comments")
public class JournalComment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false) public Long articleId;
    public Long userId;
    @Nationalized @Column(length = 120) public String authorName;
    @Nationalized @Column(nullable = false, length = 1500) public String content;
    public LocalDateTime createdAt = LocalDateTime.now();
}
