package com.greenloop.repository;

import com.greenloop.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByStatusOrderBySortAsc(Integer status);
    List<Product> findAllByOrderBySortAsc();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Product p set p.stock = p.stock - :qty
            where p.id = :id and p.status = 1 and p.stock >= :qty
            """)
    int deductStock(@Param("id") Long id, @Param("qty") Integer qty);
}
