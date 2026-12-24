package com.greenloop.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "recycle_order_item", indexes = @Index(name = "idx_order_item_order", columnList = "order_id"))
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long orderId;

    @Column(nullable = false)
    private Long itemId;

    @Column(nullable = false, length = 64)
    private String itemName;

    @Column(nullable = false, length = 32)
    private String categoryName;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal estimatedWeight;

    @Column(precision = 8, scale = 2)
    private BigDecimal actualWeight;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal pointsPerKg;
}
