package com.cosmeticstore;

import com.cosmeticstore.dto.InventoryReceiptForm;
import com.cosmeticstore.model.StockMovementType;
import com.cosmeticstore.repository.InventoryBatchRepository;
import com.cosmeticstore.service.InventoryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class InventoryManagementTests {
    @Autowired private MockMvc mockMvc;
    @Autowired private InventoryService inventoryService;
    @Autowired private InventoryBatchRepository batches;

    @BeforeEach
    void clearTestProductBatches() {
        batches.deleteAll(batches.findAll().stream()
                .filter(batch -> "MP001".equals(batch.getProduct().getProductCode()))
                .toList());
    }

    @Test
    void managerCanReceiveBatchAdjustStockAndViewExpiryWarning() throws Exception {
        MockHttpSession manager = loginAs("manager", "ManagerDev123!");
        String code = uniqueBatchCode();
        LocalDate expiresAt = LocalDate.now().plusDays(5);
        mockMvc.perform(post("/manager/inventory/receive").with(csrf()).session(manager)
                        .param("batchCode", code).param("productCode", "MP001")
                        .param("receivedAt", LocalDate.now().toString())
                        .param("expiresAt", expiresAt.toString()).param("quantity", "12"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/staff/inventory"));

        var batch = batches.findAll().stream().filter(item -> item.getBatchCode().equals(code)).findFirst().orElseThrow();
        assertEquals(12, batch.getAvailableQuantity());
        assertTrue(inventoryService.nearExpiryBatches().stream().anyMatch(item -> item.getBatchCode().equals(code)));

        mockMvc.perform(post("/manager/inventory/adjust").with(csrf()).session(manager)
                        .param("batchId", batch.getId().toString()).param("quantity", "7").param("reason", "Kiểm kê"))
                .andExpect(status().is3xxRedirection());
        assertEquals(7, batches.findById(batch.getId()).orElseThrow().getAvailableQuantity());

        mockMvc.perform(get("/staff/inventory").session(manager))
                .andExpect(status().isOk()).andExpect(view().name("inventory/list"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(code)));
    }

    @Test
    void staffCanReadInventoryButCannotReceiveOrAdjustStock() throws Exception {
        MockHttpSession staff = loginAs("staff", "StaffDev123!");
        mockMvc.perform(get("/staff/inventory").session(staff))
                .andExpect(status().isOk()).andExpect(view().name("inventory/list"));
        mockMvc.perform(post("/manager/inventory/receive").with(csrf()).session(staff))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/manager/inventory/adjust").with(csrf()).session(staff)
                        .param("batchId", "1").param("quantity", "2"))
                .andExpect(status().isForbidden());
    }

    @Test
    void stockHistoryRecordsReceiptAndAdjustmentForManagerOnly() throws Exception {
        String code = uniqueBatchCode();
        var batch = inventoryService.receive(receipt(code, 12, LocalDate.now().plusDays(50)), "manager");
        inventoryService.setQuantity(batch.getId(), 9, " Hàng vỡ ", "manager");
        assertThrows(IllegalArgumentException.class, () -> inventoryService.setQuantity(batch.getId(), 5, " ", "manager"));
        assertThrows(IllegalArgumentException.class, () -> inventoryService.setQuantity(batch.getId(), 9, "Trùng", "manager"));

        var history = inventoryService.findMovements(code, PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "id"))).getContent();
        assertEquals(2, history.size());
        assertEquals(StockMovementType.ADJUSTED, history.get(0).getType());
        assertEquals(12, history.get(0).getQuantityBefore());
        assertEquals(9, history.get(0).getQuantityAfter());
        assertEquals("Hàng vỡ", history.get(0).getReason());
        assertEquals("manager", history.get(0).getPerformedBy());
        assertEquals(StockMovementType.RECEIVED, history.get(1).getType());

        mockMvc.perform(get("/manager/inventory/history").param("q", code).session(loginAs("manager", "ManagerDev123!")))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Hàng vỡ")));
        mockMvc.perform(get("/manager/inventory/history").session(loginAs("staff", "StaffDev123!")))
                .andExpect(status().isForbidden());
    }

    @Test
    void receiptRejectsInvalidQuantityAndExpiredStock() {
        InventoryReceiptForm invalidQuantity = receipt(uniqueBatchCode(), 0, LocalDate.now().plusDays(3));
        assertThrows(IllegalArgumentException.class, () -> inventoryService.receive(invalidQuantity, "manager"));

        InventoryReceiptForm expired = receipt(uniqueBatchCode(), 4, LocalDate.now().minusDays(1));
        assertThrows(IllegalArgumentException.class, () -> inventoryService.receive(expired, "manager"));
    }

    @Test
    void fefoDeductsEarliestUnexpiredBatchFirstAndRejectsInsufficientStock() {
        String earlierCode = uniqueBatchCode();
        String laterCode = uniqueBatchCode();
        var earlier = inventoryService.receive(receipt(earlierCode, 3, LocalDate.now().plusDays(20)), "manager");
        var later = inventoryService.receive(receipt(laterCode, 6, LocalDate.now().plusDays(80)), "manager");

        inventoryService.deductByFefo("MP001", 4);

        assertEquals(0, batches.findById(earlier.getId()).orElseThrow().getAvailableQuantity());
        assertEquals(5, batches.findById(later.getId()).orElseThrow().getAvailableQuantity());
        assertThrows(IllegalArgumentException.class, () -> inventoryService.deductByFefo("MP001", 100));
    }

    private InventoryReceiptForm receipt(String code, int quantity, LocalDate expiry) {
        InventoryReceiptForm form = new InventoryReceiptForm();
        form.setBatchCode(code);
        form.setProductCode("MP001");
        form.setReceivedAt(LocalDate.now());
        form.setExpiresAt(expiry);
        form.setQuantity(quantity);
        return form;
    }

    private static String uniqueBatchCode() {
        return "BATCH-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
    }

    private MockHttpSession loginAs(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/login").with(csrf()).param("username", username).param("password", password))
                .andExpect(status().is3xxRedirection()).andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}
