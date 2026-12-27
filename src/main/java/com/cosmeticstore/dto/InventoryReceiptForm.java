package com.cosmeticstore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class InventoryReceiptForm {
    @NotBlank(message = "Vui lòng nhập mã lô hàng.")
    @Size(max = 64, message = "Mã lô hàng tối đa 64 ký tự.")
    private String batchCode;

    @NotBlank(message = "Vui lòng chọn sản phẩm.")
    private String productCode;

    @NotNull(message = "Vui lòng nhập ngày nhập.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate receivedAt;

    @NotNull(message = "Vui lòng nhập hạn sử dụng.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate expiresAt;

    @NotNull(message = "Vui lòng nhập số lượng.")
    @Positive(message = "Số lượng nhập phải lớn hơn 0.")
    private Integer quantity;

    public String getBatchCode() { return batchCode; }
    public void setBatchCode(String batchCode) { this.batchCode = batchCode; }
    public String getProductCode() { return productCode; }
    public void setProductCode(String productCode) { this.productCode = productCode; }
    public LocalDate getReceivedAt() { return receivedAt; }
    public void setReceivedAt(LocalDate receivedAt) { this.receivedAt = receivedAt; }
    public LocalDate getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDate expiresAt) { this.expiresAt = expiresAt; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
}
