package com.example.gpustore.repository;

import com.example.gpustore.model.Gpu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface GpuRepository extends JpaRepository<Gpu, Long> {

    List<Gpu> findByActiveTrueOrderByPriceAsc();

    @Query("""
        SELECT g FROM Gpu g
        WHERE g.active = true
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(g.modelName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(g.brand) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(g.bestFor) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(g.targetResolution) LIKE LOWER(CONCAT('%', :keyword, '%')))
          AND (:brand IS NULL OR :brand = '' OR LOWER(g.brand) = LOWER(:brand))
          AND (:minVram IS NULL OR g.vramGb >= :minVram)
          AND (:maxPrice IS NULL OR g.price <= :maxPrice)
          AND (:inStockOnly = false OR g.stockQuantity > 0)
        ORDER BY g.price ASC
        """)
    List<Gpu> filterCatalog(
            @Param("keyword") String keyword,
            @Param("brand") String brand,
            @Param("minVram") Integer minVram,
            @Param("maxPrice") BigDecimal maxPrice,
            @Param("inStockOnly") boolean inStockOnly
    );
}