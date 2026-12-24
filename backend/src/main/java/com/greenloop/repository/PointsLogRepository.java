package com.greenloop.repository;

import com.greenloop.domain.PointsLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PointsLogRepository extends JpaRepository<PointsLog, Long> {
    List<PointsLog> findByUserIdOrderByCreatedAtDesc(Long userId);
    boolean existsByUserIdAndEventKey(Long userId, String eventKey);
}
