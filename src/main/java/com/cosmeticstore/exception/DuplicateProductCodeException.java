package com.cosmeticstore.exception;

/** Mã sản phẩm đã được sử dụng trong Catalog. */
public class DuplicateProductCodeException extends RuntimeException {

    public DuplicateProductCodeException(String productCode) {
        super("Mã sản phẩm " + productCode + " đã tồn tại.");
    }
}
