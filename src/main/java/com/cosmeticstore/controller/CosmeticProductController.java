package com.cosmeticstore.controller;

import com.cosmeticstore.service.CosmeticProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/staff/products")
public class CosmeticProductController {
    private static final int PAGE_SIZE = 20;

    private final CosmeticProductService productService;
    public CosmeticProductController(CosmeticProductService productService) { this.productService = productService; }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) String category,
                       @RequestParam(required = false) String brand,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        var products = productService.searchPage(q, category, brand, page, PAGE_SIZE);
        model.addAttribute("products", products.getContent());
        model.addAttribute("page", products);
        model.addAttribute("query", q == null ? "" : q);
        model.addAttribute("selectedCategory", category == null ? "" : category);
        model.addAttribute("selectedBrand", brand == null ? "" : brand);
        model.addAttribute("categories", productService.availableCategories());
        model.addAttribute("brands", productService.availableBrands());
        model.addAttribute("resultCount", products.getTotalElements());
        return "products/list";
    }

    @GetMapping("/{productCode}")
    public String detail(@PathVariable String productCode, Model model) {
        model.addAttribute("product", productService.findByCode(productCode));
        return "products/detail";
    }
}