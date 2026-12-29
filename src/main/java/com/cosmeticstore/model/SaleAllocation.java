package com.cosmeticstore.model;

import com.cosmeticstore.dto.BatchAllocation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Ghi lại một dòng hàng đã lấy bao nhiêu sản phẩm từ lô nào.
 *
 * <p>{@code OrderLine} của Salespoint chỉ lưu tên và thành tiền cả dòng, nên lớp này chốt thêm mã sản phẩm và
 * đơn giá tại thời điểm bán. Dữ liệu được sao chép thay vì tham chiếu để lịch sử không đổi khi sản phẩm
 * hoặc lô hàng thay đổi về sau.</p>
 */
@Entity
@Table(name = "sale_allocations")
public class SaleAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false, length = 64)
    private String orderId;

    @Column(name = "product_id", nullable = false, length = 64)
    private String productId;

    @Column(name = "product_code", nullable = false, length = 64)
    private String productCode;

    @Column(name = "unit_price", nullable = false, precision = 19, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "batch_code", nullable = false, length = 64)
    private String batchCode;

    @Column(name = "expires_at", nullable = false)
    private LocalDate expiresAt;

    @Column(name = "sold_quantity", nullable = false)
    private int quantity;

    protected SaleAllocation() { }

    public SaleAllocation(String orderId, CosmeticProduct product, BatchAllocation batch) {
        this.orderId = orderId;
        this.productId = product.getId().toString();
        this.productCode = product.getProductCode();
        this.unitPrice = product.getPrice().getNumber().numberValue(BigDecimal.class);
        this.batchCode = batch.batchCode();
        this.expiresAt = batch.expiresAt();
        this.quantity = batch.quantity();
    }

    public Long getId() { return id; }
    public String getOrderId() { return orderId; }
    public String getProductId() { return productId; }
    public String getProductCode() { return productCode; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public String getBatchCode() { return batchCode; }
    public LocalDate getExpiresAt() { return expiresAt; }
    public int getQuantity() { return quantity; }
}
