package com.cosmeticstore.dto;

import java.time.LocalDate;

/** Số lượng thực tế đã lấy từ một lô khi xuất kho theo FEFO. */
public record BatchAllocation(String batchCode, LocalDate expiresAt, int quantity) {
}
