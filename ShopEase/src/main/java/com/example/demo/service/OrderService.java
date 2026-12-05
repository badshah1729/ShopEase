package com.example.demo.service;

import com.example.demo.entity.AppUser;
import com.example.demo.entity.Cart;
import com.example.demo.entity.CartItem;
import com.example.demo.entity.CustomerOrder;
import com.example.demo.entity.OrderItem;
import com.example.demo.entity.OrderStatus;
import com.example.demo.entity.PaymentMethod;
import com.example.demo.entity.PaymentStatus;
import com.example.demo.entity.Product;
import com.example.demo.event.OrderCancelledEvent;
import com.example.demo.event.OrderPlacedEvent;
import com.example.demo.repository.AppUserRepository;
import com.example.demo.repository.CartItemRepository;
import com.example.demo.repository.CartRepository;
import com.example.demo.repository.CustomerOrderRepository;
import com.example.demo.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final AppUserRepository users;
    private final CartRepository carts;
    private final CartItemRepository cartItems;
    private final ProductRepository products;
    private final CustomerOrderRepository orders;
    private final ApplicationEventPublisher events;

    public OrderService(AppUserRepository users, CartRepository carts, CartItemRepository cartItems,
                        ProductRepository products, CustomerOrderRepository orders,
                        ApplicationEventPublisher events) {
        this.users = users;
        this.carts = carts;
        this.cartItems = cartItems;
        this.products = products;
        this.orders = orders;
        this.events = events;
    }

    @Transactional
    public CustomerOrder placeOrder(String email, PaymentMethod method) {
        if (method == null) throw new IllegalArgumentException("Choose a checkout option.");
        AppUser user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalArgumentException("Account not found."));
        Cart cart = carts.findByUserEmailForUpdate(email)
                .orElseThrow(() -> new IllegalArgumentException("Your cart is empty."));
        List<CartItem> cartLines = new ArrayList<>(cartItems.findByCart_IdOrderById(cart.getId()));
        if (cartLines.isEmpty()) throw new IllegalArgumentException("Your cart is empty.");

        List<LockedLine> checked = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem line : cartLines) {
            Product product = products.findByIdForUpdate(line.getProduct().getId())
                    .orElseThrow(() -> new IllegalArgumentException("A product in your cart is no longer available."));
            if (line.getQuantity() < 1 || product.getStock() < line.getQuantity()) {
                throw new IllegalArgumentException("Insufficient stock for " + product.getName() + ". Please update your cart.");
            }
            BigDecimal price = product.getPrice();
            total = total.add(price.multiply(BigDecimal.valueOf(line.getQuantity())));
            checked.add(new LockedLine(line, product, price));
        }

        PaymentStatus paymentStatus = method == PaymentMethod.TEST ? PaymentStatus.NOT_REQUIRED : PaymentStatus.PENDING;
        CustomerOrder order = new CustomerOrder(user, total, method, paymentStatus);
        for (LockedLine line : checked) {
            order.addItem(new OrderItem(line.product(), line.cartItem().getQuantity(), line.price()));
            line.product().setStock(line.product().getStock() - line.cartItem().getQuantity());
        }
        CustomerOrder saved = orders.save(order);
        cartItems.deleteAll(cartLines);

        List<OrderPlacedEvent.OrderLine> emailLines = checked.stream()
                .map(line -> new OrderPlacedEvent.OrderLine(line.product().getName(),
                        line.cartItem().getQuantity(), line.price()))
                .toList();
        events.publishEvent(new OrderPlacedEvent(saved.getId(), user.getName(), user.getEmail(),
                total, method, emailLines));
        return saved;
    }

    @Transactional
    public CustomerOrder cancelMine(Long orderId, String email) {
        CustomerOrder order = orders.findByIdAndUser_EmailIgnoreCase(orderId, email)
                .orElseThrow(() -> new IllegalArgumentException("Order not found."));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalArgumentException("This order is already cancelled.");
        }
        if (order.getStatus() != OrderStatus.PLACED) {
            throw new IllegalArgumentException("This order can no longer be cancelled.");
        }

        for (OrderItem line : order.getItems()) {
            if (line.getProduct() != null) {
                Product product = products.findByIdForUpdate(line.getProduct().getId())
                        .orElseThrow(() -> new IllegalArgumentException("A product in this order is no longer available."));
                product.setStock(product.getStock() + line.getQuantity());
            }
        }

        order.cancel();
        CustomerOrder saved = orders.save(order);
        events.publishEvent(new OrderCancelledEvent(saved.getId(),
                saved.getUser().getName(), saved.getUser().getEmail()));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<CustomerOrder> findMine(String email) {
        return orders.findByUser_EmailIgnoreCaseOrderByOrderDateDesc(email);
    }

    @Transactional(readOnly = true)
    public CustomerOrder findMineById(Long id, String email) {
        return orders.findByIdAndUser_EmailIgnoreCase(id, email)
                .orElseThrow(() -> new IllegalArgumentException("Order not found."));
    }

    private record LockedLine(CartItem cartItem, Product product, BigDecimal price) { }
}
