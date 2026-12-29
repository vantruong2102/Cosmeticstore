package com.cosmeticstore.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Trả HTTP 404 khi đơn hàng không tồn tại hoặc người dùng không được phép xem đơn đó. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class OrderNotFoundException extends RuntimeException {

    public OrderNotFoundException() {
        super("Không tìm thấy đơn hàng.");
    }
}
