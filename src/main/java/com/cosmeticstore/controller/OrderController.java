package com.cosmeticstore.controller;

import com.cosmeticstore.service.OrderHistoryService;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.web.LoggedIn;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Tra cứu lịch sử đơn hàng; phạm vi được xem do {@link OrderHistoryService} quyết định. */
@Controller
@RequestMapping("/staff/orders")
public class OrderController {

    private static final int PAGE_SIZE = 15;

    private final OrderHistoryService history;

    public OrderController(OrderHistoryService history) {
        this.history = history;
    }

    @GetMapping
    public String list(@LoggedIn UserAccount viewer, @RequestParam(required = false) String q,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("query", q == null ? "" : q);
        model.addAttribute("orders", history.search(viewer, q, PageRequest.of(Math.max(page, 0), PAGE_SIZE)));
        return "orders/list";
    }

    @GetMapping("/{id}")
    public String detail(@LoggedIn UserAccount viewer, @PathVariable String id, Model model) {
        model.addAttribute("order", history.findById(viewer, id));
        return "orders/detail";
    }
}
