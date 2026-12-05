package com.example.demo.service;

import com.example.demo.entity.AppUser;
import com.example.demo.entity.Cart;
import com.example.demo.entity.CartItem;
import com.example.demo.entity.Product;
import com.example.demo.repository.AppUserRepository;
import com.example.demo.repository.CartItemRepository;
import com.example.demo.repository.CartRepository;
import com.example.demo.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartService {
    private final CartRepository carts;
    private final CartItemRepository items;
    private final ProductRepository products;
    private final AppUserRepository users;

    public CartService(CartRepository carts, CartItemRepository items, ProductRepository products, AppUserRepository users) {
        this.carts = carts;
        this.items = items;
        this.products = products;
        this.users = users;
    }

    @Transactional
    public Cart getOrCreate(String email) {
        return carts.findByUser_EmailIgnoreCase(email).orElseGet(() -> {
            AppUser user = users.findByEmailIgnoreCase(email)
                    .orElseThrow(() -> new IllegalArgumentException("Account not found."));
            return carts.save(new Cart(user));
        });
    }

    @Transactional(readOnly = true)
    public List<CartItem> getItems(String email) {
        Cart cart = carts.findByUser_EmailIgnoreCase(email).orElse(null);
        return cart == null ? List.of() : items.findByCart_IdOrderById(cart.getId());
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotal(String email) {
        return getItems(email).stream()
                .map(CartItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional
    public void add(String email, Long productId, int quantity) {
        if (quantity < 1 || quantity > 99) throw new IllegalArgumentException("Quantity must be between 1 and 99.");
        Cart cart = getOrCreate(email);
        Product product = products.findById(productId).orElseThrow(() -> new IllegalArgumentException("Product not found."));
        CartItem existing = items.findByCart_IdAndProduct_Id(cart.getId(), productId).orElse(null);
        int requested = quantity + (existing == null ? 0 : existing.getQuantity());
        if (product.getStock() < requested) throw new IllegalArgumentException("There is not enough stock for " + product.getName() + ".");
        if (existing == null) {
            CartItem newItem = new CartItem(product, quantity);
            cart.addItem(newItem);
            items.save(newItem);
        } else {
            existing.setQuantity(requested);
            items.save(existing);
        }
    }

    @Transactional
    public void updateQuantity(String email, Long itemId, int quantity) {
        if (quantity < 1 || quantity > 99) throw new IllegalArgumentException("Quantity must be between 1 and 99.");
        Cart cart = carts.findByUser_EmailIgnoreCase(email).orElseThrow(() -> new IllegalArgumentException("Cart item not found."));
        CartItem item = items.findById(itemId).filter(found -> found.getCart().getId().equals(cart.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found."));
        if (item.getProduct().getStock() < quantity) throw new IllegalArgumentException("There is not enough stock available.");
        item.setQuantity(quantity);
        items.save(item);
    }

    @Transactional
    public void remove(String email, Long itemId) {
        Cart cart = carts.findByUser_EmailIgnoreCase(email).orElseThrow(() -> new IllegalArgumentException("Cart item not found."));
        CartItem item = items.findById(itemId).filter(found -> found.getCart().getId().equals(cart.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found."));

        // Cart.items is the owning collection for orphan removal. Remove the row
        // from the collection so JPA's in-memory state and database stay aligned.
        cart.removeItem(item);
    }
}
