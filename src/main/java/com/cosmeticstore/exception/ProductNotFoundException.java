package com.cosmeticstore.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Trả HTTP 404 khi không tìm thấy sản phẩm theo mã. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(String productCode) {
        super("Không tìm thấy sản phẩm có mã " + productCode + ".");
    }
}
