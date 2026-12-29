package com.cosmeticstore.exception;

/**
 * Báo một giao dịch bán hàng vi phạm quy tắc nghiệp vụ. Vì là {@link RuntimeException} nên khi ném ra
 * trong phương thức {@code @Transactional}, toàn bộ thay đổi của giao dịch được hoàn tác.
 */
public class SaleException extends RuntimeException {

    public SaleException(String message) {
        super(message);
    }
}
