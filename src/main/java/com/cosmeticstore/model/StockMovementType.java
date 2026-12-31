package com.cosmeticstore.model;

/** Loại thay đổi tồn kho do quản lý thực hiện. */
public enum StockMovementType {
    RECEIVED("Nhập lô"),
    ADJUSTED("Điều chỉnh");

    private final String label;

    StockMovementType(String label) { this.label = label; }

    public String getLabel() { return label; }
}
