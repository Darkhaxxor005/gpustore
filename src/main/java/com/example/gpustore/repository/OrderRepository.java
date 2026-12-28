package com.example.gpustore.repository;

import com.example.gpustore.model.CustomerOrder;
import com.example.gpustore.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    Optional<CustomerOrder> findByOrderCode(String orderCode);

    boolean existsByOrderCode(String orderCode);

    List<CustomerOrder> findAllByOrderByCreatedAtDesc();

    @Query("""
        SELECT o FROM CustomerOrder o
        WHERE (:status IS NULL OR o.status = :status)
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(o.orderCode) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(o.customerName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(o.customerPhone) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(o.gpuModelName) LIKE LOWER(CONCAT('%', :keyword, '%')))
        ORDER BY o.createdAt DESC
        """)
    List<CustomerOrder> filterOrders(
            @Param("keyword") String keyword,
            @Param("status") OrderStatus status
    );
}