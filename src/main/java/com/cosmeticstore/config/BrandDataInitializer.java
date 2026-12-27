package com.cosmeticstore.config;

import com.cosmeticstore.model.Brand;
import com.cosmeticstore.model.CosmeticProduct;
import com.cosmeticstore.repository.BrandRepository;
import com.cosmeticstore.repository.CosmeticProductCatalog;
import org.salespointframework.core.DataInitializer;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Backfill idempotente da coluna de marca legada para a relação Brand. */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class BrandDataInitializer implements DataInitializer {
    private final CosmeticProductCatalog products;
    private final BrandRepository brands;
    public BrandDataInitializer(CosmeticProductCatalog products, BrandRepository brands) {
        this.products = products; this.brands = brands;
    }

    @Override
    public void initialize() {
        Map<String, Brand> byName = new HashMap<>();
        for (Brand brand : brands.findAll()) byName.put(brand.getNormalizedName(), brand);
        for (CosmeticProduct product : products.findAll()) {
            String displayName = product.getBrand();
            if (displayName == null || displayName.isBlank()) continue;
            String normalized = Brand.normalizeName(displayName);
            Brand brand = byName.get(normalized);
            if (brand == null) {
                String code = generatedCode(displayName);
                brand = brands.findByNormalizedName(normalized).orElseGet(() -> brands.save(
                        new Brand(code, displayName, null, "")));
                byName.put(normalized, brand);
            }
            if (product.getBrandEntity() == null || !product.getBrandEntity().getId().equals(brand.getId())) {
                product.assignBrand(brand);
                products.save(product);
            }
        }
    }

    private static String generatedCode(String name) {
        String base = name.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "-").replaceAll("^-|-$", "");
        if (base.isBlank()) base = "BRAND";
        String code = ("BR-" + base);
        if (code.length() <= 32) return code;
        return "BR-" + base.substring(0, 20) + "-" + shortHash(name);
    }

    private static String shortHash(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return String.format("%02X%02X%02X", bytes[0], bytes[1], bytes[2]);
        } catch (NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }
}