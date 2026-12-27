package com.cosmeticstore.service;

import com.cosmeticstore.dto.InventoryReceiptForm;
import com.cosmeticstore.model.CosmeticProduct;
import com.cosmeticstore.model.InventoryBatch;
import com.cosmeticstore.repository.CosmeticProductCatalog;
import com.cosmeticstore.repository.InventoryBatchRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class InventoryService {
    private final InventoryBatchRepository batches;
    private final CosmeticProductCatalog products;
    private final int expiryWarningDays;

    public InventoryService(InventoryBatchRepository batches, CosmeticProductCatalog products,
                            @Value("${cosmeticstore.inventory.expiry-warning-days:30}") int expiryWarningDays) {
        this.batches = batches;
        this.products = products;
        if (expiryWarningDays < 0) throw new IllegalArgumentException("Số ngày cảnh báo hạn dùng không được âm.");
        this.expiryWarningDays = expiryWarningDays;
    }

    @Transactional(readOnly = true)
    public List<InventoryBatch> allBatches() {
        return batches.findAllByOrderByExpiresAtAscReceivedAtAscBatchCodeAsc();
    }

    @Transactional(readOnly = true)
    public Map<String, Integer> stockByProductCode() {
        Map<String, Integer> stock = new LinkedHashMap<>();
        for (InventoryBatch batch : batches.findAll()) {
            stock.merge(batch.getProduct().getProductCode(), batch.getAvailableQuantity(), Integer::sum);
        }
        return stock;
    }

    @Transactional(readOnly = true)
    public List<InventoryBatch> nearExpiryBatches() {
        LocalDate today = LocalDate.now();
        LocalDate warningDate = today.plusDays(expiryWarningDays);
        return allBatches().stream()
                .filter(batch -> batch.getAvailableQuantity() > 0)
                .filter(batch -> !batch.getExpiresAt().isBefore(today) && !batch.getExpiresAt().isAfter(warningDate))
                .toList();
    }

    @Transactional
    public InventoryBatch receive(InventoryReceiptForm form) {
        String batchCode = normalizeBatchCode(form.getBatchCode());
        if (batches.existsByBatchCodeIgnoreCase(batchCode)) {
            throw new IllegalArgumentException("Mã lô hàng đã tồn tại.");
        }
        CosmeticProduct product = products.findByProductCode(normalizeProductCode(form.getProductCode()))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm được chọn."));
        if (form.getReceivedAt() == null || form.getExpiresAt() == null) {
            throw new IllegalArgumentException("Ngày nhập và hạn sử dụng là bắt buộc.");
        }
        if (form.getReceivedAt().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Ngày nhập không thể ở tương lai.");
        }
        if (form.getExpiresAt().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Không thể nhập lô hàng đã hết hạn.");
        }
        if (form.getQuantity() == null || form.getQuantity() <= 0) {
            throw new IllegalArgumentException("Số lượng nhập phải lớn hơn 0.");
        }
        return batches.save(new InventoryBatch(batchCode, product, form.getReceivedAt(), form.getExpiresAt(), form.getQuantity()));
    }

    @Transactional
    public InventoryBatch setQuantity(Long batchId, int quantity) {
        InventoryBatch batch = batches.findByIdForUpdate(batchId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy lô hàng."));
        if (quantity < 0) throw new IllegalArgumentException("Số lượng tồn không được âm.");
        if (quantity > batch.getAvailableQuantity() && batch.getExpiresAt().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Không thể tăng tồn kho của lô đã hết hạn.");
        }
        batch.setAvailableQuantity(quantity);
        return batches.save(batch);
    }

    /** Xuất hàng theo FEFO; kiểm tra đủ tồn trước khi cập nhật để không xuất dở dang. */
    @Transactional
    public List<InventoryBatch> deductByFefo(String productCode, int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Số lượng xuất phải lớn hơn 0.");
        CosmeticProduct product = products.findByProductCode(normalizeProductCode(productCode))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm."));
        List<InventoryBatch> available = batches.findAvailableForFefo(product).stream()
                .filter(batch -> !batch.getExpiresAt().isBefore(LocalDate.now())).toList();
        int total = available.stream().mapToInt(InventoryBatch::getAvailableQuantity).sum();
        if (total < quantity) throw new IllegalArgumentException("Tồn kho không đủ để xuất số lượng yêu cầu.");

        int remaining = quantity;
        for (InventoryBatch batch : available) {
            int used = Math.min(batch.getAvailableQuantity(), remaining);
            if (used > 0) {
                batch.deduct(used);
                remaining -= used;
            }
            if (remaining == 0) break;
        }
        return batches.saveAll(available.stream().filter(batch -> batch.getAvailableQuantity() >= 0).toList());
    }

    public int getExpiryWarningDays() { return expiryWarningDays; }

    private static String normalizeProductCode(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }
    private static String normalizeBatchCode(String code) {
        if (code == null || code.isBlank()) throw new IllegalArgumentException("Mã lô hàng không được để trống.");
        return code.trim().toUpperCase(Locale.ROOT);
    }
}
