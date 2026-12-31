package com.cosmeticstore.service;

import com.cosmeticstore.dto.BatchAllocation;
import com.cosmeticstore.dto.InventoryReceiptForm;
import com.cosmeticstore.model.CosmeticProduct;
import com.cosmeticstore.model.InventoryBatch;
import com.cosmeticstore.model.StockMovement;
import com.cosmeticstore.model.StockMovementType;
import com.cosmeticstore.repository.CosmeticProductCatalog;
import com.cosmeticstore.repository.InventoryBatchRepository;
import com.cosmeticstore.repository.StockMovementRepository;
import org.salespointframework.inventory.MultiInventory;
import org.salespointframework.inventory.MultiInventoryItem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Quản lý tồn kho theo lô. Số lượng nằm trong {@link MultiInventory} của Salespoint; Salespoint không tự trừ loại kho
 * này khi hoàn tất đơn vì không biết trừ dòng nào, nên lớp này chọn lô theo FEFO.
 */
@Service
public class InventoryService {

    private static final int MAX_REASON_LENGTH = 200;
    private final InventoryBatchRepository batches;
    private final MultiInventory<MultiInventoryItem> stockItems;
    private final StockMovementRepository movements;
    private final CosmeticProductCatalog products;
    private final int expiryWarningDays;

    public InventoryService(InventoryBatchRepository batches, MultiInventory<MultiInventoryItem> stockItems,
                            StockMovementRepository movements,
                            CosmeticProductCatalog products,
                            @Value("${cosmeticstore.inventory.expiry-warning-days:30}") int expiryWarningDays) {
        this.batches = batches;
        this.stockItems = stockItems;
        this.movements = movements;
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

    /** Ghi nhận một lô hàng nhập kho và người thực hiện. */
    @Transactional
    public InventoryBatch receive(InventoryReceiptForm form, String performedBy) {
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
        return register(new InventoryBatch(batchCode, product, form.getReceivedAt(), form.getExpiresAt(), form.getQuantity()),
                performedBy);
    }

    /**
     * Lưu lô mới cùng dòng tồn kho Salespoint và lịch sử nhập. Dòng tồn phải được lưu trước vì lô tham chiếu tới nó.
     */
    @Transactional
    public InventoryBatch register(InventoryBatch batch, String performedBy) {
        stockItems.save(batch.getStock());
        InventoryBatch saved = batches.save(batch);
        movements.save(new StockMovement(StockMovementType.RECEIVED, saved, 0, "Nhập lô mới", performedBy));
        return saved;
    }

    /** Điều chỉnh tồn của một lô theo kết quả kiểm kê; bắt buộc có lý do và luôn lưu lại số cũ, số mới. */
    @Transactional
    public InventoryBatch setQuantity(Long batchId, int quantity, String reason, String performedBy) {
        String normalizedReason = reason == null ? "" : reason.trim();
        if (normalizedReason.isEmpty() || normalizedReason.length() > MAX_REASON_LENGTH) {
            throw new IllegalArgumentException("Vui lòng nhập lý do điều chỉnh (tối đa " + MAX_REASON_LENGTH + " ký tự).");
        }
        InventoryBatch batch = batches.findByIdForUpdate(batchId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy lô hàng."));
        if (quantity < 0) throw new IllegalArgumentException("Số lượng tồn không được âm.");
        if (quantity > batch.getAvailableQuantity() && batch.getExpiresAt().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Không thể tăng tồn kho của lô đã hết hạn.");
        }
        int before = batch.getAvailableQuantity();
        if (quantity == before) throw new IllegalArgumentException("Số lượng mới trùng với số lượng hiện tại.");
        batch.setAvailableQuantity(quantity);
        stockItems.save(batch.getStock());
        movements.save(new StockMovement(StockMovementType.ADJUSTED, batch, before, normalizedReason, performedBy));
        return batch;
    }

    /** Lịch sử nhập và điều chỉnh, lọc theo mã lô hoặc mã sản phẩm. */
    @Transactional(readOnly = true)
    public Page<StockMovement> findMovements(String keyword, Pageable pageable) {
        String text = keyword == null ? "" : keyword.trim();
        return movements.findByBatchCodeContainingIgnoreCaseOrProductCodeContainingIgnoreCase(text, text, pageable);
    }

    /** Số lượng còn bán được của từng sản phẩm; không tính các lô đã hết hạn. */
    @Transactional(readOnly = true)
    public Map<String, Integer> sellableStockByProductCode() {
        Map<String, Integer> stock = new LinkedHashMap<>();
        for (InventoryBatch batch : batches.findAll()) {
            if (!batch.isExpired()) {
                stock.merge(batch.getProduct().getProductCode(), batch.getAvailableQuantity(), Integer::sum);
            }
        }
        return stock;
    }

    /**
     * Xuất hàng theo FEFO; kiểm tra đủ tồn trước khi cập nhật để không xuất dở dang.
     *
     * @return số lượng đã lấy từ từng lô, theo thứ tự hạn sử dụng tăng dần
     */
    @Transactional
    public List<BatchAllocation> deductByFefo(String productCode, int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Số lượng xuất phải lớn hơn 0.");
        CosmeticProduct product = products.findByProductCode(normalizeProductCode(productCode))
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm."));
        List<InventoryBatch> available = batches.findForFefoUpdate(product).stream()
                .filter(batch -> !batch.isExpired() && batch.getAvailableQuantity() > 0).toList();
        int total = available.stream().mapToInt(InventoryBatch::getAvailableQuantity).sum();
        if (total < quantity) throw new IllegalArgumentException("Tồn kho không đủ để xuất số lượng yêu cầu.");

        List<BatchAllocation> allocations = new ArrayList<>();
        int remaining = quantity;
        for (InventoryBatch batch : available) {
            if (remaining == 0) break;
            int used = Math.min(batch.getAvailableQuantity(), remaining);
            batch.deduct(used);
            stockItems.save(batch.getStock());
            allocations.add(new BatchAllocation(batch.getBatchCode(), batch.getExpiresAt(), used));
            remaining -= used;
        }
        return allocations;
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
