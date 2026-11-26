package com.ares.shop.model;
import jakarta.persistence.*; import java.time.LocalDateTime;
/** Lịch sử email và kết quả bàn giao cho máy chủ SMTP. */
@Entity
public class EmailLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public String toAddr; public String subject; public String kind;
    @Lob @Column(length = 20000) public String body;
    public String deliveryStatus;
    public LocalDateTime sentAt;
    public LocalDateTime createdAt = LocalDateTime.now();
}
