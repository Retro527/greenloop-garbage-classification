package com.greenloop.repository;

import com.greenloop.domain.GarbageItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface GarbageItemRepository extends JpaRepository<GarbageItem, Long> {
    List<GarbageItem> findByCategoryIdAndStatusOrderBySearchCountDesc(Long categoryId, Integer status);
    List<GarbageItem> findByStatusOrderBySearchCountDesc(Integer status);
    List<GarbageItem> findAllByOrderByCategoryIdAscIdAsc();
    long countByCategoryIdAndStatus(Long categoryId, Integer status);
    boolean existsByCategoryIdAndName(Long categoryId, String name);

    @Query("""
            select i from GarbageItem i
            where i.status = 1
              and (:categoryId is null or i.categoryId = :categoryId)
              and (:keyword = '' or lower(i.name) like lower(concat('%', :keyword, '%'))
                   or lower(i.alias) like lower(concat('%', :keyword, '%')))
            order by i.searchCount desc, i.id asc
            """)
    List<GarbageItem> search(@Param("keyword") String keyword, @Param("categoryId") Long categoryId);
}
