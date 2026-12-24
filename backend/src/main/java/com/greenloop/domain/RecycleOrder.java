package com.greenloop.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "recycle_order", indexes = {
        @Index(name = "idx_order_user", columnList = "user_id"),
        @Index(name = "idx_order_recycler", columnList = "recycler_id"),
        @Index(name = "idx_order_status", columnList = "status")
})
public class RecycleOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String orderNo;

    @Column(nullable = false)
    private Long userId;

    private Long recyclerId;

    @Column(nullable = false, length = 32)
    private String contactName;

    @Column(nullable = false, length = 20)
    private String contactPhone;

    @Column(nullable = false, length = 255)
    private String addressDetail;

    @Column(nullable = false, length = 12)
    private String regionCode;

    @Column(nullable = false)
    private LocalDate appointmentDate;

    @Column(nullable = false, length = 20)
    private String timeSlot;

    @Column(nullable = false, length = 24)
    private String status = DomainConstants.OrderStatus.PENDING;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal estimatedWeight = BigDecimal.ZERO;

    @Column(precision = 8, scale = 2)
    private BigDecimal actualWeight;

    @Column(nullable = false)
    private Integer pointsAwarded = 0;

    @Column(length = 255)
    private String remark;

    @Column(length = 255)
    private String cancelReason;

    private LocalDateTime acceptedAt;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private LocalDateTime cancelledAt;

    @Version
    private Integer version = 0;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
