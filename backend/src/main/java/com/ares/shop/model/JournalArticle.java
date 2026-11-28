package com.ares.shop.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Nationalized;
import java.time.LocalDateTime;

@Entity
@Table(name = "journal_articles")
public class JournalArticle {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, length = 160) public String slug;
    @Nationalized @Column(nullable = false, length = 220) public String title;
    @Column(length = 32) public String category = "REVIEW"; // REVIEW | GUIDE | UNBOXING | NEWS
    @Column(length = 500) public String coverImage;
    @Nationalized @Column(length = 1000) public String excerpt;
    @Nationalized @Column(length = org.hibernate.Length.LONG32) public String content;
    @Column(length = 500) public String videoUrl;
    @Nationalized @Column(length = 120) public String authorName = "Ban biên tập ARES";
    @Column(length = 500) public String taggedProductIds; // comma-separated product IDs
    public int viewsCount;
    public int likesCount;
    public boolean published = true;
    public boolean featured = false;
    public Integer issueNumber;
    public LocalDateTime publishedAt;
    public LocalDateTime createdAt = LocalDateTime.now();
    public LocalDateTime updatedAt = LocalDateTime.now();
}
