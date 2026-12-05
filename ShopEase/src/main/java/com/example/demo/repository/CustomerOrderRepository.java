package com.example.demo.repository;

import com.example.demo.entity.CustomerOrder;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, Long> {
    @EntityGraph(attributePaths = {"items", "items.product"})
    List<CustomerOrder> findByUser_EmailIgnoreCaseOrderByOrderDateDesc(String email);

    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<CustomerOrder> findByIdAndUser_EmailIgnoreCase(Long id, String email);
}
