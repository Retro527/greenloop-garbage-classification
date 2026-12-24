package com.greenloop.repository;

import com.greenloop.domain.RecycleOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface RecycleOrderRepository extends JpaRepository<RecycleOrder, Long> {
    List<RecycleOrder> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<RecycleOrder> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, String status);
    List<RecycleOrder> findByRecyclerIdOrderByCreatedAtDesc(Long recyclerId);
    List<RecycleOrder> findByRecyclerIdAndStatusOrderByCreatedAtDesc(Long recyclerId, String status);
    List<RecycleOrder> findByStatusOrderByCreatedAtDesc(String status);
    List<RecycleOrder> findAllByOrderByCreatedAtDesc();
    long countByStatus(String status);
    long countByRecyclerIdAndStatus(Long recyclerId, String status);
    List<RecycleOrder> findByCreatedAtAfter(LocalDateTime after);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update RecycleOrder o
            set o.recyclerId = :recyclerId, o.status = 'ACCEPTED',
                o.acceptedAt = :now, o.version = o.version + 1
            where o.id = :orderId and o.status = 'PENDING_DISPATCH' and o.recyclerId is null
            """)
    int accept(@Param("orderId") Long orderId,
               @Param("recyclerId") Long recyclerId,
               @Param("now") LocalDateTime now);
}
