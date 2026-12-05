package com.example.demo.service;

import com.example.demo.dto.ProductForm;
import com.example.demo.entity.Product;
import com.example.demo.repository.CartItemRepository;
import com.example.demo.repository.OrderItemRepository;
import com.example.demo.repository.ProductRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {
    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderItemRepository orderItemRepository;

    public ProductService(ProductRepository productRepository,
                          CartItemRepository cartItemRepository,
                          OrderItemRepository orderItemRepository) {
        this.productRepository = productRepository;
        this.cartItemRepository = cartItemRepository;
        this.orderItemRepository = orderItemRepository;
    }

    public List<Product> findAll() {
        return productRepository.findAll();
    }

    public long count() {
        return productRepository.count();
    }

    public Product findById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Transactional
    public Product create(ProductForm form) {
        Product product = new Product(form.getName().trim(), form.getDescription().trim(),
                form.getPrice(), form.getStock(), normalizeImageUrl(form.getImageUrl()));
        return productRepository.save(product);
    }

    @Transactional
    public Product update(Long id, ProductForm form) {
        Product product = findById(id);
        product.setName(form.getName().trim());
        product.setDescription(form.getDescription().trim());
        product.setPrice(form.getPrice());
        product.setStock(form.getStock());
        product.setImageUrl(normalizeImageUrl(form.getImageUrl()));
        return productRepository.save(product);
    }

    @Transactional
    public void delete(Long id) {
        Product product = findById(id);

        // Cart lines are not historical records and should not block catalog removal.
        cartItemRepository.deleteByProduct_Id(id);

        // Preserve historical orders using OrderItem's purchase-time snapshots.
        orderItemRepository.detachProductFromOrderItems(id);

        productRepository.delete(product);
    }

    private String normalizeImageUrl(String imageUrl) {
        return imageUrl == null || imageUrl.isBlank() ? null : imageUrl.trim();
    }
}
