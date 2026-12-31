package com.cosmeticstore.controller;

import com.cosmeticstore.exception.ProductNotFoundException;
import com.cosmeticstore.exception.SaleException;
import com.cosmeticstore.service.CartService;
import com.cosmeticstore.service.CosmeticProductService;
import com.cosmeticstore.service.SaleService;
import org.salespointframework.order.Cart;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.web.LoggedIn;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttributes;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

/** Màn hình bán hàng. Giỏ hàng được giữ trong session của từng người dùng. */
@Controller
@RequestMapping("/staff/cart")
@SessionAttributes("cart")
public class CartController {

    private static final String CART_PAGE = "redirect:/staff/cart";

    private final CartService cartService;
    private final SaleService saleService;
    private final CosmeticProductService productService;

    public CartController(CartService cartService, SaleService saleService, CosmeticProductService productService) {
        this.cartService = cartService;
        this.saleService = saleService;
        this.productService = productService;
    }

    /** Tạo giỏ trống khi session chưa có giỏ. */
    @ModelAttribute("cart")
    Cart initializeCart() {
        return new Cart();
    }

    @GetMapping
    public String show(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "") String category,
                       Model model) {
        model.addAttribute("query", q);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("categories", productService.availableCategories());
        model.addAttribute("products", cartService.findSellable(q, category));
        return "sales/cart";
    }

    @PostMapping("/add")
    public String add(@ModelAttribute(name = "cart", binding = false) Cart cart, @RequestParam String productCode,
                      @RequestParam int quantity, @RequestParam(defaultValue = "") String q,
                      @RequestParam(defaultValue = "") String category, RedirectAttributes redirect) {
        synchronized (cart) {
            cartService.add(cart, productCode, quantity);
        }
        redirect.addFlashAttribute("successMessage", "Đã thêm sản phẩm vào giỏ hàng.");
        if (!q.isBlank()) redirect.addAttribute("q", q);
        if (!category.isBlank()) redirect.addAttribute("category", category);
        return CART_PAGE;
    }

    @PostMapping("/update")
    public String update(@ModelAttribute(name = "cart", binding = false) Cart cart, @RequestParam String itemId,
                         @RequestParam int quantity, RedirectAttributes redirect) {
        synchronized (cart) {
            cartService.changeQuantity(cart, itemId, quantity);
        }
        redirect.addFlashAttribute("successMessage", "Đã cập nhật số lượng.");
        return CART_PAGE;
    }

    @PostMapping("/remove")
    public String remove(@ModelAttribute(name = "cart", binding = false) Cart cart, @RequestParam String itemId,
                         RedirectAttributes redirect) {
        synchronized (cart) {
            cartService.remove(cart, itemId);
        }
        redirect.addFlashAttribute("successMessage", "Đã bỏ sản phẩm khỏi giỏ hàng.");
        return CART_PAGE;
    }

    @PostMapping("/checkout")
    public String checkout(@ModelAttribute(name = "cart", binding = false) Cart cart, @LoggedIn UserAccount seller,
                           @RequestParam BigDecimal cashReceived, RedirectAttributes redirect) {
        SaleService.Receipt receipt;
        // Khóa theo giỏ để bấm "Xác nhận" hai lần liên tiếp không tạo hai đơn.
        synchronized (cart) {
            receipt = saleService.checkout(cart, seller, cashReceived);
            cart.clear();
        }
        redirect.addFlashAttribute("successMessage", "Bán hàng thành công.");
        redirect.addFlashAttribute("change", receipt.change());
        redirect.addAttribute("id", receipt.orderId());
        return "redirect:/staff/orders/{id}";
    }

    @ExceptionHandler({SaleException.class, ProductNotFoundException.class})
    String handleRejectedSale(RuntimeException exception, RedirectAttributes redirect) {
        redirect.addFlashAttribute("errorMessage", exception.getMessage());
        return CART_PAGE;
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    String handleInvalidInput(RedirectAttributes redirect) {
        redirect.addFlashAttribute("errorMessage", "Số lượng phải là số nguyên dương và số tiền phải là số hợp lệ.");
        return CART_PAGE;
    }
}
