package com.cosmeticstore.controller;

import com.cosmeticstore.dto.CosmeticProductForm;
import com.cosmeticstore.exception.DuplicateProductCodeException;
import com.cosmeticstore.model.CosmeticProduct;
import com.cosmeticstore.service.CosmeticProductService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/manager/products")
public class ManagerCosmeticProductController {
    private final CosmeticProductService productService;
    public ManagerCosmeticProductController(CosmeticProductService productService) { this.productService = productService; }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new CosmeticProductForm()); model.addAttribute("editing", false);
        addBrands(model); return "products/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") CosmeticProductForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        model.addAttribute("editing", false); addBrands(model);
        if (result.hasErrors()) return "products/form";
        try {
            CosmeticProduct product = productService.create(form);
            redirect.addFlashAttribute("successMessage", "Đã thêm sản phẩm " + product.getProductCode() + ".");
            return "redirect:/staff/products/" + product.getProductCode();
        } catch (DuplicateProductCodeException ex) {
            result.rejectValue("productCode", "duplicate", ex.getMessage()); return "products/form";
        } catch (IllegalArgumentException ex) {
            result.rejectValue("brand", "invalid", ex.getMessage()); return "products/form";
        }
    }

    @GetMapping("/{productCode}/edit")
    public String editForm(@PathVariable String productCode, Model model) {
        CosmeticProduct product = productService.findByCode(productCode);
        model.addAttribute("form", CosmeticProductForm.from(product)); model.addAttribute("editing", true);
        model.addAttribute("currentCode", product.getProductCode()); addBrands(model);
        return "products/form";
    }

    @PostMapping("/{productCode}")
    public String update(@PathVariable String productCode, @Valid @ModelAttribute("form") CosmeticProductForm form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        model.addAttribute("editing", true); model.addAttribute("currentCode", productCode); addBrands(model);
        if (result.hasErrors()) return "products/form";
        try {
            CosmeticProduct product = productService.update(productCode, form);
            redirect.addFlashAttribute("successMessage", "Đã cập nhật sản phẩm " + product.getProductCode() + ".");
            return "redirect:/staff/products/" + product.getProductCode();
        } catch (DuplicateProductCodeException ex) {
            result.rejectValue("productCode", "duplicate", ex.getMessage()); return "products/form";
        } catch (IllegalArgumentException ex) {
            result.rejectValue("brand", "invalid", ex.getMessage()); return "products/form";
        }
    }

    @PostMapping("/{productCode}/discontinue")
    public String discontinue(@PathVariable String productCode, RedirectAttributes redirect) {
        CosmeticProduct product = productService.discontinue(productCode);
        redirect.addFlashAttribute("successMessage", "Đã ngừng kinh doanh sản phẩm " + product.getProductCode() + ".");
        return "redirect:/staff/products/" + product.getProductCode();
    }

    private void addBrands(Model model) { model.addAttribute("brands", productService.activeBrands()); }
}