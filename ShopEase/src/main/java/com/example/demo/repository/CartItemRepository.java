package com.example.demo.repository;

import com.example.demo.entity.CartItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    Optional<CartItem> findByCart_IdAndProduct_Id(Long cartId, Long productId);
    List<CartItem> findByCart_IdOrderById(Long cartId);

    // Remove deleted products from all customer carts before deleting the product row.
    long deleteByProduct_Id(Long productId);
}
