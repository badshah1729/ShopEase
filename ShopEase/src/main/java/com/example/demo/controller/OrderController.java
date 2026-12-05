package com.example.demo.controller;

import com.example.demo.dto.CheckoutForm;
import com.example.demo.entity.CustomerOrder;
import com.example.demo.service.CartService;
import com.example.demo.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class OrderController {
    private final CartService cartService;
    private final OrderService orderService;
    public OrderController(CartService cartService, OrderService orderService) {
        this.cartService = cartService;
        this.orderService = orderService;
    }

    @GetMapping("/checkout")
    public String checkout(Authentication auth, Model model, RedirectAttributes redirect) {
        var items = cartService.getItems(auth.getName());
        if (items.isEmpty()) {
            redirect.addFlashAttribute("error", "Your cart is empty.");
            return "redirect:/cart";
        }
        model.addAttribute("items", items);
        model.addAttribute("total", cartService.getTotal(auth.getName()));
        model.addAttribute("checkout", new CheckoutForm());
        return "checkout";
    }

    @PostMapping("/checkout")
    public String placeOrder(Authentication auth, @Valid @ModelAttribute("checkout") CheckoutForm form,
                             BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("items", cartService.getItems(auth.getName()));
            model.addAttribute("total", cartService.getTotal(auth.getName()));
            return "checkout";
        }
        try {
            CustomerOrder order = orderService.placeOrder(auth.getName(), form.getPaymentMethod());
            return "redirect:/orders/" + order.getId() + "/success";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/cart";
        }
    }

    @PostMapping("/orders/{id}/cancel")
    public String cancelOrder(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        try {
            orderService.cancelMine(id, auth.getName());
            redirect.addFlashAttribute("success", "Order #" + id + " has been cancelled. Stock was restored.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/orders/" + id;
    }

    @GetMapping("/orders")
    public String myOrders(Authentication auth, Model model) {
        model.addAttribute("orders", orderService.findMine(auth.getName()));
        return "my-orders";
    }

    @GetMapping("/orders/{id}")
    public String orderDetails(@PathVariable Long id, Authentication auth, Model model) {
        model.addAttribute("order", orderService.findMineById(id, auth.getName()));
        return "order-details";
    }

    @GetMapping("/orders/{id}/success")
    public String orderSuccess(@PathVariable Long id, Authentication auth, Model model) {
        model.addAttribute("order", orderService.findMineById(id, auth.getName()));
        return "order-success";
    }
}
