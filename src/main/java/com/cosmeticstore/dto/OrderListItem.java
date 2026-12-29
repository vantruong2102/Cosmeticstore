package com.cosmeticstore.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Một dòng trong danh sách lịch sử đơn hàng. */
public record OrderListItem(String id, LocalDateTime createdAt, String seller, String status, BigDecimal total) {

    /** Mã rút gọn để dễ đọc trên giao diện. */
    public String shortId() {
        return id.substring(0, 8).toUpperCase();
    }
}
