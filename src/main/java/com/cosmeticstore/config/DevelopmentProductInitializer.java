package com.cosmeticstore.config;

import com.cosmeticstore.model.CosmeticProduct;
import com.cosmeticstore.repository.CosmeticProductCatalog;
import org.javamoney.moneta.Money;
import org.salespointframework.core.DataInitializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

/** Nạp danh mục tham khảo một lần theo mã sản phẩm trong môi trường dev. */
@Component
@Profile("dev")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class DevelopmentProductInitializer implements DataInitializer {

    private final CosmeticProductCatalog catalog;
    private final Resource productData;

    public DevelopmentProductInitializer(
            CosmeticProductCatalog catalog,
            @Value("classpath:data/cosmetic-products.csv") Resource productData) {
        this.catalog = catalog;
        this.productData = productData;
    }

    @Override
    public void initialize() {
        try (var reader = new BufferedReader(new InputStreamReader(productData.getInputStream(), StandardCharsets.UTF_8))) {
            reader.readLine(); // Bỏ qua dòng tiêu đề CSV.
            String row;
            while ((row = reader.readLine()) != null) {
                if (row.isBlank()) continue;
                String[] fields = row.split(",", -1);
                if (fields.length != 10) {
                    throw new IllegalStateException("Dòng dữ liệu sản phẩm không đủ 10 cột: " + row);
                }

                String code = fields[0].trim();
                String imagePath = fields[9].trim();
                var existing = catalog.findByProductCode(code);
                if (existing.isPresent()) {
                    // Bổ sung ảnh cho dữ liệu mẫu cũ nhưng giữ ảnh tùy chỉnh đã lưu.
                    CosmeticProduct product = existing.get();
                    if (product.getImagePath().equals("/images/products/placeholder.svg") || product.getImagePath().startsWith("/images/products/")) {
                        product.setImagePath(imagePath);
                        catalog.save(product);
                    }
                    continue;
                }

                var product = new CosmeticProduct(
                        code,
                        fields[1].trim(),
                        Money.of(new BigDecimal(fields[4].trim()), "VND"),
                        fields[2].trim(),
                        fields[5].trim(),
                        fields[6].trim(),
                        fields[3].trim());
                product.setImagePath(imagePath);
                catalog.save(product);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Không thể đọc dữ liệu sản phẩm mẫu trong profile dev.", exception);
        }
    }
}
