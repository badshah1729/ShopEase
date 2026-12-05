package com.example.demo.controller;

import com.example.demo.service.CartService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@Validated
public class CartController {
    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping("/cart")
    public String cart(Authentication authentication, Model model) {
        model.addAttribute("items", cartService.getItems(authentication.getName()));
        model.addAttribute("total", cartService.getTotal(authentication.getName()));
        return "cart";
    }

    @PostMapping("/cart/items")
    public String add(Authentication authentication,
                      @RequestParam Long productId,
                      @RequestParam(defaultValue = "1") @Min(1) @Max(99) int quantity,
                      RedirectAttributes redirect) {
        try {
            cartService.add(authentication.getName(), productId, quantity);
            redirect.addFlashAttribute("success", "Product added to your cart.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/cart/items/{id}/quantity")
    public String update(Authentication authentication,
                         @PathVariable Long id,
                         @RequestParam @Min(1) @Max(99) int quantity,
                         RedirectAttributes redirect) {
        try {
            cartService.updateQuantity(authentication.getName(), id, quantity);
            redirect.addFlashAttribute("success", "Cart quantity updated.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/cart/items/{id}/remove")
    public String remove(Authentication authentication, @PathVariable Long id, RedirectAttributes redirect) {
        try {
            cartService.remove(authentication.getName(), id);
            redirect.addFlashAttribute("success", "Product removed from your cart.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/cart";
    }
}
