package com.cosmeticstore.controller;

import com.cosmeticstore.service.InventoryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

/** Trang chủ: giới thiệu cho khách, lối tắt công việc cho người đã đăng nhập. */
@Controller
public class HomeController {

    private final InventoryService inventory;

    public HomeController(InventoryService inventory) {
        this.inventory = inventory;
    }

    @GetMapping({"/", "/home"})
    public String home(Principal user, Model model) {
        if (user != null) {
            model.addAttribute("nearExpiryBatches", inventory.nearExpiryBatches());
        }
        return "home";
    }
}
