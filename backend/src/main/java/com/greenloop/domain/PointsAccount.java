package com.greenloop.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "points_account")
public class PointsAccount {
    @Id
    private Long userId;

    @Column(nullable = false)
    private Integer balance = 0;

    @Column(nullable = false)
    private Integer totalEarned = 0;

    @Column(nullable = false)
    private Integer totalSpent = 0;

    @Version
    private Integer version = 0;
}
