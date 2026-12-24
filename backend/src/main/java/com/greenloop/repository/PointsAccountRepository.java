package com.greenloop.repository;

import com.greenloop.domain.PointsAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PointsAccountRepository extends JpaRepository<PointsAccount, Long> {
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update PointsAccount a
            set a.balance = a.balance - :cost, a.totalSpent = a.totalSpent + :cost, a.version = a.version + 1
            where a.userId = :userId and a.balance >= :cost
            """)
    int deduct(@Param("userId") Long userId, @Param("cost") Integer cost);
}
