package com.cosmeticstore.controller;

import com.cosmeticstore.dto.InventoryReceiptForm;
import com.cosmeticstore.service.CosmeticProductService;
import com.cosmeticstore.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
public class InventoryController {
    private final InventoryService inventoryService;
    private final CosmeticProductService productService;

    public InventoryController(InventoryService inventoryService, CosmeticProductService productService) {
        this.inventoryService = inventoryService;
        this.productService = productService;
    }

    @GetMapping("/staff/inventory")
    public String inventory(Model model) {
        if (!model.containsAttribute("receiptForm")) {
            InventoryReceiptForm form = new InventoryReceiptForm();
            form.setReceivedAt(LocalDate.now());
            form.setExpiresAt(LocalDate.now().plusYears(1));
            form.setQuantity(1);
            model.addAttribute("receiptForm", form);
        }
        populateInventory(model);
        return "inventory/list";
    }

    @PostMapping("/manager/inventory/receive")
    public String receive(@Valid @ModelAttribute("receiptForm") InventoryReceiptForm form,
                          BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            populateInventory(model);
            return "inventory/list";
        }
        try {
            var batch = inventoryService.receive(form);
            redirect.addFlashAttribute("successMessage", "Đã nhập " + batch.getAvailableQuantity()
                    + " sản phẩm vào lô " + batch.getBatchCode() + ".");
        } catch (IllegalArgumentException exception) {
            model.addAttribute("inventoryError", exception.getMessage());
            populateInventory(model);
            return "inventory/list";
        }
        return "redirect:/staff/inventory";
    }

    @PostMapping("/manager/inventory/adjust")
    public String adjust(@RequestParam Long batchId, @RequestParam int quantity, RedirectAttributes redirect) {
        try {
            inventoryService.setQuantity(batchId, quantity);
            redirect.addFlashAttribute("successMessage", "Đã cập nhật số lượng tồn của lô hàng.");
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("inventoryError", exception.getMessage());
        }
        return "redirect:/staff/inventory";
    }

    private void populateInventory(Model model) {
        model.addAttribute("batches", inventoryService.allBatches());
        model.addAttribute("stockByProduct", inventoryService.stockByProductCode());
        model.addAttribute("nearExpiryBatches", inventoryService.nearExpiryBatches());
        model.addAttribute("products", productService.search(null, null, null));
        model.addAttribute("expiryWarningDays", inventoryService.getExpiryWarningDays());
    }
}
