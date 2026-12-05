package com.example.demo.controller;

import com.example.demo.entity.Product;
import com.example.demo.service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class StoreController {
    private final ProductService products;
    public StoreController(ProductService products) { this.products = products; }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("products", products.findAll());
        return "index";
    }

    @GetMapping("/products")
    public String products(Model model) {
        model.addAttribute("products", products.findAll());
        return "products";
    }

    @GetMapping("/products/{id}")
    public String productDetails(@PathVariable Long id, Model model) {
        Product product = products.findById(id);
        model.addAttribute("product", product);
        return "product-details";
    }
}
