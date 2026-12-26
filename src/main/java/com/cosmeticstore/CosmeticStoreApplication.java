package com.cosmeticstore;

import org.salespointframework.EnableSalespoint;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Điểm khởi chạy ứng dụng và kích hoạt cấu hình nền tảng Salespoint. */
@SpringBootApplication
@EnableSalespoint
public class CosmeticStoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(CosmeticStoreApplication.class, args);
    }
}
