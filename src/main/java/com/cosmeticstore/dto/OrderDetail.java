package com.cosmeticstore.dto;

import java.math.BigDecimal;
import java.util.List;

/** Thông tin đầy đủ của một đơn hàng, lấy theo dữ liệu đã chốt tại thời điểm bán. */
public record OrderDetail(OrderListItem summary, List<Line> lines) {

    /** Một dòng hàng cùng các lô đã xuất. */
    public record Line(String productCode, String productName, BigDecimal unitPrice, int quantity,
                       BigDecimal total, List<BatchAllocation> batches) {
    }
}
