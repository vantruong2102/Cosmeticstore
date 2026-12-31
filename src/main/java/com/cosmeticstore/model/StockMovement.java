package com.cosmeticstore.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Một lần nhập hoặc điều chỉnh tồn kho, lưu để tra cứu và kiểm tra lại theo yêu cầu FR-06.
 *
 * <p>Bản ghi chỉ được thêm, không sửa. Mã lô, sản phẩm và người thực hiện được sao chép để lịch sử không đổi khi
 * dữ liệu gốc thay đổi. Lượng hàng xuất bán được lưu riêng trong {@link SaleAllocation}.</p>
 */
@Entity
@Table(name = "stock_movements")
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 20)
    private StockMovementType type;

    @Column(name = "batch_code", nullable = false, length = 64)
    private String batchCode;

    @Column(name = "product_code", nullable = false, length = 64)
    private String productCode;

    @Column(name = "product_name", nullable = false)
    private String productName;

    @Column(name = "quantity_before", nullable = false)
    private int quantityBefore;

    @Column(name = "quantity_after", nullable = false)
    private int quantityAfter;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "performed_by", nullable = false)
    private String performedBy;

    @Column(name = "performed_at", nullable = false)
    private LocalDateTime performedAt;

    protected StockMovement() { }

    public StockMovement(StockMovementType type, InventoryBatch batch, int quantityBefore, String reason,
                         String performedBy) {
        this.type = type;
        this.batchCode = batch.getBatchCode();
        this.productCode = batch.getProduct().getProductCode();
        this.productName = batch.getProduct().getName();
        this.quantityBefore = quantityBefore;
        this.quantityAfter = batch.getAvailableQuantity();
        this.reason = reason;
        this.performedBy = performedBy;
        this.performedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public StockMovementType getType() { return type; }
    public String getBatchCode() { return batchCode; }
    public String getProductCode() { return productCode; }
    public String getProductName() { return productName; }
    public int getQuantityBefore() { return quantityBefore; }
    public int getQuantityAfter() { return quantityAfter; }
    public int getDifference() { return quantityAfter - quantityBefore; }
    public String getReason() { return reason; }
    public String getPerformedBy() { return performedBy; }
    public LocalDateTime getPerformedAt() { return performedAt; }
}
