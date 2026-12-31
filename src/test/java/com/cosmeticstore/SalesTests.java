package com.cosmeticstore;

import com.cosmeticstore.dto.InventoryReceiptForm;
import com.cosmeticstore.exception.OrderNotFoundException;
import com.cosmeticstore.exception.SaleException;
import com.cosmeticstore.model.CosmeticProduct;
import com.cosmeticstore.model.InventoryBatch;
import com.cosmeticstore.repository.CosmeticProductCatalog;
import com.cosmeticstore.repository.InventoryBatchRepository;
import com.cosmeticstore.repository.SaleAllocationRepository;
import com.cosmeticstore.service.CartService;
import com.cosmeticstore.service.InventoryService;
import com.cosmeticstore.service.OrderHistoryService;
import com.cosmeticstore.service.SaleService;
import org.javamoney.moneta.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.MultiInventory;
import org.salespointframework.inventory.MultiInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Kiểm thử luồng bán hàng và các quy tắc nghiệp vụ liên quan (Mục 6 và 10.2 của đề). */
@SpringBootTest
@AutoConfigureMockMvc
class SalesTests {

    private static final BigDecimal ENOUGH_CASH = new BigDecimal("1000000000");

    @Autowired private MockMvc mockMvc;
    @Autowired private CartService cartService;
    @Autowired private SaleService saleService;
    @Autowired private OrderHistoryService history;
    @Autowired private InventoryService inventory;
    @Autowired private InventoryBatchRepository batches;
    @Autowired private MultiInventory<MultiInventoryItem> stockItems;
    @Autowired private SaleAllocationRepository allocations;
    @Autowired private CosmeticProductCatalog products;
    @Autowired private UserAccountManagement accounts;

    private UserAccount staff;
    private UserAccount manager;
    private String first;
    private String second;

    /** Mỗi test dùng hai sản phẩm mới để không phụ thuộc dữ liệu mẫu hay test khác. */
    @BeforeEach
    void createProducts() {
        staff = accounts.findByUsername("staff").orElseThrow();
        manager = accounts.findByUsername("manager").orElseThrow();
        first = product("A", 100_000);
        second = product("B", 250_000);
    }

    @Test
    void cartTotalIsCalculatedFromPriceAndQuantity() {
        stock(first, 10, 100);
        stock(second, 10, 100);
        Cart cart = new Cart();
        cartService.add(cart, first, 2);
        cartService.add(cart, second, 1);
        assertEquals(0, cart.getPrice().getNumber().numberValue(BigDecimal.class).compareTo(new BigDecimal("450000")));

        cartService.changeQuantity(cart, cart.iterator().next().getId(), 5);
        assertEquals(0, cart.getPrice().getNumber().numberValue(BigDecimal.class).compareTo(new BigDecimal("750000")));
    }

    @Test
    void cartRejectsInvalidQuantityExcessStockAndDiscontinuedProduct() {
        stock(first, 3, 100);
        Cart cart = new Cart();
        assertThrows(SaleException.class, () -> cartService.add(cart, first, 0));
        assertThrows(SaleException.class, () -> cartService.add(cart, first, -1));
        assertThrows(SaleException.class, () -> cartService.add(cart, first, 4));

        CosmeticProduct discontinued = products.findByProductCode(first).orElseThrow();
        discontinued.discontinue();
        products.save(discontinued);
        assertThrows(SaleException.class, () -> cartService.add(cart, first, 1));
        assertTrue(cart.isEmpty());
    }

    @Test
    void successfulSaleUsesFefoAndKeepsPriceAtTimeOfSale() {
        InventoryBatch later = stock(first, 5, 90);
        InventoryBatch earlier = stock(first, 3, 10);
        Cart cart = new Cart();
        cartService.add(cart, first, 4);

        var receipt = saleService.checkout(cart, staff, new BigDecimal("500000"));

        assertEquals(0, receipt.change().compareTo(new BigDecimal("100000")));
        assertEquals(0, available(earlier));
        assertEquals(4, available(later));
        // Tồn trong Inventory của Salespoint phải khớp với tổng các lô.
        assertEquals(4, stockItems.findByProductIdentifier(products.findByProductCode(first).orElseThrow().getId())
                .getTotalQuantity().getAmount().intValueExact());

        CosmeticProduct product = products.findByProductCode(first).orElseThrow();
        String soldName = product.getName();
        product.setPrice(Money.of(999_000, "VND"));
        product.setName("Tên mới");
        products.save(product);

        var detail = history.findById(staff, receipt.orderId());
        var line = detail.lines().getFirst();
        assertEquals("Hoàn tất", detail.summary().status());
        assertEquals(first, line.productCode());
        assertEquals(soldName, line.productName());
        assertEquals(4, line.quantity());
        assertEquals(0, line.unitPrice().compareTo(new BigDecimal("100000")));
        assertEquals(List.of(earlier.getBatchCode(), later.getBatchCode()),
                line.batches().stream().map(it -> it.batchCode()).toList());
    }

    @Test
    void insufficientStockRejectsWholeSaleAndChangesNothing() {
        InventoryBatch firstBatch = stock(first, 5, 100);
        InventoryBatch secondBatch = stock(second, 5, 100);
        Cart cart = new Cart();
        cartService.add(cart, first, 2);
        cartService.add(cart, second, 5);
        inventory.setQuantity(secondBatch.getId(), 1, "Kiểm kê", "manager"); // Tồn giảm sau khi đã thêm vào giỏ.
        assertSaleRejectedWithoutSideEffects(cart, ENOUGH_CASH);
        assertEquals(5, available(firstBatch));
        assertEquals(1, available(secondBatch));
    }

    @Test
    void insufficientCashRejectsSaleAndChangesNothing() {
        InventoryBatch batch = stock(first, 5, 100);
        Cart cart = new Cart();
        cartService.add(cart, first, 2);
        assertSaleRejectedWithoutSideEffects(cart, new BigDecimal("199999"));
        assertEquals(5, available(batch));
    }

    @Test
    void changedPriceOrDiscontinuedProductIsRejectedAtCheckout() {
        InventoryBatch batch = stock(first, 5, 100);
        Cart cart = new Cart();
        cartService.add(cart, first, 1);
        CosmeticProduct product = products.findByProductCode(first).orElseThrow();
        product.setPrice(Money.of(120_000, "VND"));
        products.save(product);
        assertSaleRejectedWithoutSideEffects(cart, ENOUGH_CASH);

        product = products.findByProductCode(first).orElseThrow();
        product.setPrice(Money.of(100_000, "VND"));
        product.discontinue();
        products.save(product);
        assertSaleRejectedWithoutSideEffects(cart, ENOUGH_CASH);
        assertEquals(5, available(batch));
    }

    @Test
    void expiredBatchIsNeverSold() {
        InventoryBatch expired = inventory.register(new InventoryBatch(batchCode(),
                products.findByProductCode(first).orElseThrow(), LocalDate.now().minusDays(30),
                LocalDate.now().minusDays(1), 10), "manager");
        assertThrows(SaleException.class, () -> cartService.add(new Cart(), first, 1));
        assertThrows(IllegalArgumentException.class, () -> inventory.deductByFefo(first, 1));
        assertEquals(10, available(expired));
    }

    @Test
    void onlyOneOfTwoConcurrentSalesGetsTheLastItem() throws Exception {
        InventoryBatch batch = stock(first, 1, 100);
        Cart staffCart = new Cart();
        Cart managerCart = new Cart();
        cartService.add(staffCart, first, 1);
        cartService.add(managerCart, first, 1);

        CountDownLatch start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            Future<Boolean> one = pool.submit(sale(staffCart, staff, start));
            Future<Boolean> two = pool.submit(sale(managerCart, manager, start));
            start.countDown();
            assertTrue(one.get() ^ two.get(), "Chỉ một giao dịch được thành công");
        }
        assertEquals(0, available(batch));
    }

    @Test
    void staffOnlySeesOwnOrdersWhileManagerSeesAll() {
        stock(first, 5, 100);
        UserAccount other = accounts.create("staff-" + UUID.randomUUID().toString().substring(0, 8),
                UnencryptedPassword.of("OtherDev123!"), Role.of("STAFF"));
        Cart cart = new Cart();
        cartService.add(cart, first, 1);
        String orderId = saleService.checkout(cart, staff, ENOUGH_CASH).orderId();
        var page = PageRequest.of(0, 15);

        assertThrows(OrderNotFoundException.class, () -> history.findById(other, orderId));
        assertEquals(0, history.search(other, orderId, page).getTotalElements());
        assertEquals(1, history.search(staff, orderId, page).getTotalElements());
        assertEquals(1, history.search(manager, orderId, page).getTotalElements());
        assertEquals(orderId, history.findById(manager, orderId).summary().id());
    }

    @Test
    void staffCompletesSaleThroughWebPages() throws Exception {
        stock(first, 5, 100);
        MockHttpSession session = (MockHttpSession) mockMvc.perform(post("/login").with(csrf())
                        .param("username", "staff").param("password", "StaffDev123!"))
                .andExpect(status().is3xxRedirection()).andReturn().getRequest().getSession(false);

        mockMvc.perform(get("/staff/cart").param("q", first).session(session))
                .andExpect(status().isOk()).andExpect(content().string(containsString(first)));
        mockMvc.perform(post("/staff/cart/add").with(csrf()).session(session)
                        .param("productCode", first).param("quantity", "1.5"))
                .andExpect(redirectedUrl("/staff/cart")).andExpect(flash().attributeExists("errorMessage"));
        mockMvc.perform(post("/staff/cart/add").with(csrf()).session(session)
                        .param("productCode", first).param("quantity", "2"))
                .andExpect(redirectedUrl("/staff/cart")).andExpect(flash().attributeExists("successMessage"));
        mockMvc.perform(get("/staff/cart").session(session))
                .andExpect(status().isOk()).andExpect(content().string(containsString("200.000")));

        String orderUrl = mockMvc.perform(post("/staff/cart/checkout").with(csrf()).session(session)
                        .param("cashReceived", "200000"))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        assertNotNull(orderUrl);
        assertTrue(orderUrl.startsWith("/staff/orders/"), orderUrl);
        mockMvc.perform(get(orderUrl).session(session))
                .andExpect(status().isOk()).andExpect(content().string(containsString(first)));
        mockMvc.perform(get("/staff/orders").session(session))
                .andExpect(status().isOk()).andExpect(view().name("orders/list"));

        // Giỏ đã được xóa nên gửi lại không tạo đơn thứ hai.
        mockMvc.perform(post("/staff/cart/checkout").with(csrf()).session(session).param("cashReceived", "200000"))
                .andExpect(redirectedUrl("/staff/cart")).andExpect(flash().attributeExists("errorMessage"));
    }

    @Test
    void homeShowsWorkspaceOnlyAfterLoginAndSalePageFiltersByCategory() throws Exception {
        stock(first, 5, 10);
        mockMvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Lô gần hết hạn"))));

        MockHttpSession session = (MockHttpSession) mockMvc.perform(post("/login").with(csrf())
                        .param("username", "staff").param("password", "StaffDev123!"))
                .andReturn().getRequest().getSession(false);
        mockMvc.perform(get("/").session(session)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Lô gần hết hạn")));
        mockMvc.perform(get("/staff/cart").param("q", first).param("category", "Kiểm thử").session(session))
                .andExpect(status().isOk()).andExpect(content().string(containsString(first)));
        mockMvc.perform(get("/staff/cart").param("q", first).param("category", "Không tồn tại").session(session))
                .andExpect(status().isOk()).andExpect(content().string(not(containsString("Sản phẩm " + first))));
    }

    @Test
    void salePagesRequireLogin() throws Exception {
        mockMvc.perform(get("/staff/cart")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/staff/orders")).andExpect(status().is3xxRedirection());
    }

    private void assertSaleRejectedWithoutSideEffects(Cart cart, BigDecimal cash) {
        long orderCount = history.search(manager, null, PageRequest.of(0, 1)).getTotalElements();
        long allocationCount = allocations.count();
        assertThrows(SaleException.class, () -> saleService.checkout(cart, staff, cash));
        assertEquals(orderCount, history.search(manager, null, PageRequest.of(0, 1)).getTotalElements());
        assertEquals(allocationCount, allocations.count());
        assertFalse(cart.isEmpty());
    }

    private Callable<Boolean> sale(Cart cart, UserAccount seller, CountDownLatch start) {
        return () -> {
            start.await();
            try {
                saleService.checkout(cart, seller, ENOUGH_CASH);
                return true;
            } catch (SaleException exception) {
                return false;
            }
        };
    }

    private String product(String prefix, int price) {
        String code = prefix + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        products.save(new CosmeticProduct(code, "Sản phẩm " + code, Money.of(price, "VND"),
                "CeraVe", "50ml", "Dùng cho kiểm thử", "Kiểm thử"));
        return code;
    }

    private InventoryBatch stock(String productCode, int quantity, int daysUntilExpiry) {
        InventoryReceiptForm form = new InventoryReceiptForm();
        form.setBatchCode(batchCode());
        form.setProductCode(productCode);
        form.setReceivedAt(LocalDate.now());
        form.setExpiresAt(LocalDate.now().plusDays(daysUntilExpiry));
        form.setQuantity(quantity);
        return inventory.receive(form, "manager");
    }

    private int available(InventoryBatch batch) {
        return batches.findById(batch.getId()).orElseThrow().getAvailableQuantity();
    }

    private static String batchCode() {
        return "SALE-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
    }
}
