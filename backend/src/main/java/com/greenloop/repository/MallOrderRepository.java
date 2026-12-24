package com.greenloop.repository;

import com.greenloop.domain.MallOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MallOrderRepository extends JpaRepository<MallOrder, Long> {
    List<MallOrder> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<MallOrder> findAllByOrderByCreatedAtDesc();
}
