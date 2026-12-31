package com.cosmeticstore.config;

import com.cosmeticstore.model.InventoryBatch;
import com.cosmeticstore.repository.CosmeticProductCatalog;
import com.cosmeticstore.repository.InventoryBatchRepository;
import com.cosmeticstore.service.InventoryService;
import org.salespointframework.core.DataInitializer;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/** Tạo lô hàng mẫu đủ các tình huống trình diễn: nhiều lô, gần hết hạn, đã hết hạn và chỉ còn một sản phẩm. */
@Component
@Profile("dev")
public class DevelopmentInventoryInitializer implements DataInitializer {

    private final CosmeticProductCatalog products;
    private final InventoryBatchRepository batches;
    private final InventoryService inventory;

    public DevelopmentInventoryInitializer(CosmeticProductCatalog products, InventoryBatchRepository batches,
                                           InventoryService inventory) {
        this.products = products;
        this.batches = batches;
        this.inventory = inventory;
    }

    @Override
    public void initialize() {
        LocalDate today = LocalDate.now();
        seed("DEMO-MP002-A", "MP002", today.plusDays(20), 5);
        seed("DEMO-MP002-B", "MP002", today.plusDays(180), 20);
        seed("DEMO-MP003-HET-HAN", "MP003", today.minusDays(5), 10);
        seed("DEMO-MP003-B", "MP003", today.plusDays(200), 8);
        seed("DEMO-MP004-CUOI", "MP004", today.plusDays(120), 1);
        for (int number = 5; number <= 30; number++) {
            String code = "MP%03d".formatted(number);
            seed("DEMO-" + code, code, today.plusDays(300), 30);
        }
    }

    private void seed(String batchCode, String productCode, LocalDate expiresAt, int quantity) {
        if (batches.existsByBatchCodeIgnoreCase(batchCode)) return;
        products.findByProductCode(productCode).ifPresent(product -> inventory.register(
                new InventoryBatch(batchCode, product, LocalDate.now().minusDays(30), expiresAt, quantity),
                "Dữ liệu mẫu"));
    }
}
