package com.example.demo.controller;

import com.example.demo.dto.ProductForm;
import com.example.demo.service.ProductNotFoundException;
import com.example.demo.service.ProductService;
import com.example.demo.service.UserManagementService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final ProductService productService;
    private final UserManagementService userManagementService;

    public AdminController(ProductService productService, UserManagementService userManagementService) {
        this.productService = productService;
        this.userManagementService = userManagementService;
    }

    @GetMapping({"", "/dashboard"})
    public String dashboard(Model model) {
        model.addAttribute("productCount", productService.count());
        return "admin/dashboard";
    }

    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("customers", userManagementService.findCustomers());
        return "admin/users";
    }

    @PostMapping("/users/{id}/status")
    public String updateUserStatus(@PathVariable Long id, @RequestParam boolean enabled, RedirectAttributes redirect) {
        try {
            userManagementService.setCustomerEnabled(id, enabled);
            redirect.addFlashAttribute("success", enabled ? "Customer account enabled." : "Customer account disabled.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @GetMapping("/products")
    public String products(Model model) {
        model.addAttribute("products", productService.findAll());
        return "admin/products";
    }

    @GetMapping("/products/new")
    public String addProductForm(Model model) {
        model.addAttribute("product", new ProductForm());
        return "admin/add-product";
    }

    @PostMapping("/products")
    public String createProduct(@Valid @ModelAttribute("product") ProductForm form,
                                BindingResult bindingResult, RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) return "admin/add-product";
        productService.create(form);
        redirectAttributes.addFlashAttribute("success", "Product added successfully.");
        return "redirect:/admin/products";
    }

    @GetMapping("/products/{id}/edit")
    public String editProductForm(@PathVariable Long id, Model model) {
        model.addAttribute("productId", id);
        model.addAttribute("product", ProductForm.from(productService.findById(id)));
        return "admin/edit-product";
    }

    @PostMapping("/products/{id}")
    public String updateProduct(@PathVariable Long id, @Valid @ModelAttribute("product") ProductForm form,
                                BindingResult bindingResult, Model model,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("productId", id);
            return "admin/edit-product";
        }
        productService.update(id, form);
        redirectAttributes.addFlashAttribute("success", "Product updated successfully.");
        return "redirect:/admin/products";
    }

    @PostMapping("/products/{id}/delete")
    public String deleteProduct(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        productService.delete(id);
        redirectAttributes.addFlashAttribute("success", "Product deleted successfully.");
        return "redirect:/admin/products";
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(ProductNotFoundException.class)
    public String productNotFound(ProductNotFoundException exception, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", exception.getMessage());
        return "redirect:/admin/products";
    }
}
