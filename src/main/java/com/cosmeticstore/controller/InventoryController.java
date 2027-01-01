package com.cosmeticstore.controller;

import com.cosmeticstore.dto.InventoryReceiptForm;
import com.cosmeticstore.service.CosmeticProductService;
import com.cosmeticstore.service.InventoryService;
import jakarta.validation.Valid;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.web.LoggedIn;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
    private static final int HISTORY_PAGE_SIZE = 20;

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

    @PostMapping("/staff/inventory/expired-reports")
    public String reportExpired(@RequestParam Long batchId, @LoggedIn UserAccount staff,
                                RedirectAttributes redirect) {
        try {
            inventoryService.reportExpiredBatch(batchId, staff.getUsername());
            redirect.addFlashAttribute("successMessage", "Đã gửi báo cáo lô hết hạn cho quản lý.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("inventoryError", ex.getMessage());
        }
        return "redirect:/staff/inventory";
    }

    @PostMapping("/manager/inventory/expired-reports/{reportId}/discontinue")
    public String discontinueExpiredReport(@org.springframework.web.bind.annotation.PathVariable Long reportId,
                                           @LoggedIn UserAccount manager, RedirectAttributes redirect) {
        try {
            inventoryService.discontinueFromExpiredReport(reportId, manager.getUsername());
            redirect.addFlashAttribute("successMessage", "Đã ngừng kinh doanh sản phẩm và xử lý báo cáo hết hạn.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("inventoryError", ex.getMessage());
        }
        return "redirect:/staff/inventory";
    }

    @PostMapping("/manager/inventory/batches/{batchId}/discontinue")
    public String discontinueExpiredBatch(@org.springframework.web.bind.annotation.PathVariable Long batchId,
                                          @LoggedIn UserAccount manager, RedirectAttributes redirect) {
        try {
            inventoryService.discontinueExpiredBatch(batchId, manager.getUsername());
            redirect.addFlashAttribute("successMessage", "Đã ngừng kinh doanh sản phẩm thuộc lô hết hạn.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("inventoryError", ex.getMessage());
        }
        return "redirect:/staff/inventory";
    }

    @PostMapping("/manager/inventory/receive")
    public String receive(@Valid @ModelAttribute("receiptForm") InventoryReceiptForm form,
                          BindingResult result, @LoggedIn UserAccount manager, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            populateInventory(model);
            return "inventory/list";
        }
        try {
            var batch = inventoryService.receive(form, manager.getUsername());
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
    public String adjust(@RequestParam Long batchId, @RequestParam int quantity,
                         @RequestParam(defaultValue = "") String reason, @LoggedIn UserAccount manager,
                         RedirectAttributes redirect) {
        try {
            inventoryService.setQuantity(batchId, quantity, reason, manager.getUsername());
            redirect.addFlashAttribute("successMessage", "Đã cập nhật số lượng tồn của lô hàng.");
        } catch (IllegalArgumentException exception) {
            redirect.addFlashAttribute("inventoryError", exception.getMessage());
        }
        return "redirect:/staff/inventory";
    }

    /** Lịch sử nhập và điều chỉnh kho, bản ghi mới nhất trước. */
    @GetMapping("/manager/inventory/history")
    public String history(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page,
                          Model model) {
        var pageable = PageRequest.of(Math.max(page, 0), HISTORY_PAGE_SIZE, Sort.by(Sort.Direction.DESC, "id"));
        model.addAttribute("query", q);
        model.addAttribute("movements", inventoryService.findMovements(q, pageable));
        return "inventory/history";
    }

    private void populateInventory(Model model) {
        model.addAttribute("batches", inventoryService.allBatches());
        model.addAttribute("stockByProduct", inventoryService.stockByProductCode());
        model.addAttribute("nearExpiryBatches", inventoryService.nearExpiryBatches());
        model.addAttribute("pendingExpiredBatchIds", inventoryService.pendingExpiredBatchIds());
        model.addAttribute("pendingExpiredReports", inventoryService.pendingExpiredReports());
        model.addAttribute("products", productService.search(null, null, null));
        model.addAttribute("expiryWarningDays", inventoryService.getExpiryWarningDays());
        model.addAttribute("expiryActionDays", inventoryService.getExpiryActionDays());
    }
}
