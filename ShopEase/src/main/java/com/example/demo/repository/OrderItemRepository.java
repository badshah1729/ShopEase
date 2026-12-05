package com.example.demo.repository;

import com.example.demo.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    /**
     * Order items retain productName, imageUrl, price, and quantity snapshots.
     * Detaching the optional product relation allows catalog deletion without
     * changing historical order details.
     */
    @Modifying
    @Query("update OrderItem oi set oi.product = null where oi.product.id = :productId")
    int detachProductFromOrderItems(@Param("productId") Long productId);
}
