package com.greenloop.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "message", indexes = {
        @Index(name = "idx_message_user", columnList = "user_id"),
        @Index(name = "idx_message_read", columnList = "user_id,is_read")
})
public class Message {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false, length = 24)
    private String type;

    @Column(nullable = false, length = 64)
    private String title;

    @Column(nullable = false, length = 500)
    private String content;

    @Column(length = 24)
    private String bizType;

    private Long bizId;

    @Column(nullable = false)
    private Boolean isRead = false;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
