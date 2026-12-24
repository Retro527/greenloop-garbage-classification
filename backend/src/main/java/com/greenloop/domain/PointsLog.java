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
@Table(name = "points_log", uniqueConstraints = @UniqueConstraint(name = "uk_points_event", columnNames = {"user_id", "event_key"}))
public class PointsLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Integer changeAmount;

    @Column(nullable = false, length = 24)
    private String type;

    @Column(nullable = false, length = 64)
    private String eventKey;

    @Column(nullable = false)
    private Integer balanceAfter;

    private Long bizId;

    @Column(length = 255)
    private String remark;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
