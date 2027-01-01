package com.cosmeticstore.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.salespointframework.inventory.MultiInventoryItem;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Một lô hàng nhập kho của một sản phẩm, được theo dõi riêng theo hạn sử dụng.
 *
 * <p>Số lượng còn lại do {@link MultiInventoryItem} của Salespoint quản lý. Lớp này chỉ bổ sung những gì
 * framework không có: mã lô, ngày nhập và hạn sử dụng.</p>
 */
@Entity
@Table(name = "inventory_batches", uniqueConstraints =
        @UniqueConstraint(name = "uk_inventory_batch_code", columnNames = "batch_code"))
public class InventoryBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_code", nullable = false, length = 64)
    private String batchCode;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private CosmeticProduct product;

    @Column(name = "received_at", nullable = false)
    private LocalDate receivedAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDate expiresAt;

    @Column(name = "received_quantity", nullable = false)
    private int receivedQuantity;

    @OneToOne(fetch = FetchType.EAGER, optional = false, cascade = CascadeType.REMOVE)
    @JoinColumn(name = "stock_item_id", nullable = false, unique = true)
    private MultiInventoryItem stock;

    protected InventoryBatch() { }

    public InventoryBatch(String batchCode, CosmeticProduct product, LocalDate receivedAt,
                          LocalDate expiresAt, int quantity) {
        this.batchCode = requireText(batchCode, "Mã lô hàng không được để trống.");
        this.product = Objects.requireNonNull(product, "Sản phẩm không được để trống.");
        this.receivedAt = Objects.requireNonNull(receivedAt, "Ngày nhập không được để trống.");
        this.expiresAt = Objects.requireNonNull(expiresAt, "Hạn sử dụng không được để trống.");
        if (expiresAt.isBefore(receivedAt)) {
            throw new IllegalArgumentException("Hạn sử dụng phải sau hoặc bằng ngày nhập.");
        }
        if (quantity <= 0) throw new IllegalArgumentException("Số lượng nhập phải lớn hơn 0.");
        this.receivedQuantity = quantity;
        this.stock = new MultiInventoryItem(product, product.createQuantity((long) quantity));
    }

    /** Điều chỉnh số lượng còn lại về đúng giá trị kiểm kê. */
    public void setAvailableQuantity(int quantity) {
        if (quantity < 0) throw new IllegalArgumentException("Số lượng tồn không được âm.");
        int difference = quantity - getAvailableQuantity();
        if (difference > 0) stock.increaseQuantity(product.createQuantity((long) difference));
        if (difference < 0) stock.decreaseQuantity(product.createQuantity((long) -difference));
    }

    public void deduct(int quantity) {
        if (quantity <= 0 || quantity > getAvailableQuantity()) {
            throw new IllegalArgumentException("Số lượng xuất không hợp lệ.");
        }
        stock.decreaseQuantity(product.createQuantity((long) quantity));
    }

    public Long getId() { return id; }
    public String getBatchCode() { return batchCode; }
    public CosmeticProduct getProduct() { return product; }
    public LocalDate getReceivedAt() { return receivedAt; }
    public LocalDate getExpiresAt() { return expiresAt; }
    public int getReceivedQuantity() { return receivedQuantity; }
    public int getAvailableQuantity() { return stock.getQuantity().getAmount().intValueExact(); }
    public MultiInventoryItem getStock() { return stock; }
    public boolean isExpired() { return expiresAt.isBefore(LocalDate.now()); }
    /** Đếm ngày lịch bao gồm cả ngày hiện tại; lô quá hạn trả về số âm. */
    public long getDaysUntilExpiry() {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), expiresAt);
        return days < 0 ? days : days + 1;
    }
    /** Lô đã hết hạn hoặc sẽ hết hạn trong số ngày được cấu hình cho thao tác xử lý. */
    public boolean isWithinExpiryActionWindow(int days) {
        if (days < 0) throw new IllegalArgumentException("Số ngày xử lý hạn dùng không được âm.");
        return isExpired() || getDaysUntilExpiry() < days;
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(message);
        return value.trim();
    }
}
