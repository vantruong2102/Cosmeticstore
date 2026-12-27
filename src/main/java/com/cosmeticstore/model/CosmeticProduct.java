package com.cosmeticstore.model;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import org.salespointframework.catalog.Product;

import javax.money.MonetaryAmount;
import java.util.Objects;

/** Product Salespoint mở rộng, có quan hệ tới thương hiệu được quản lý trong database. */
@Entity
@DiscriminatorValue("COSMETIC")
public class CosmeticProduct extends Product {

    @Column(unique = true, length = 64)
    private String productCode;

    // Giữ cột cũ để migrate dữ liệu và tương thích với database đã có sản phẩm.
    @Column(name = "brand", length = 100)
    private String legacyBrand;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "brand_id")
    private Brand brandEntity;

    @Column(length = 32)
    private String volume;

    @Column(length = 2000)
    private String description;

    @Column(length = 255)
    private String imagePath = "/images/products/placeholder.svg";

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ProductStatus status;

    protected CosmeticProduct() { super(); }

    /** Constructor tương thích dữ liệu cũ; BrandDataInitializer sẽ backfill quan hệ. */
    public CosmeticProduct(String productCode, String name, MonetaryAmount price,
                           String brand, String volume, String description, String category) {
        super(name, price);
        this.productCode = requireText(productCode, "Mã sản phẩm không được để trống.");
        this.legacyBrand = requireText(brand, "Thương hiệu không được để trống.");
        this.volume = normalizeOptional(volume);
        this.description = normalizeOptional(description);
        this.imagePath = "/images/products/placeholder.svg";
        this.status = ProductStatus.ACTIVE;
        addCategory(requireText(category, "Danh mục không được để trống."));
    }

    public void updateDetails(String productCode, String name, MonetaryAmount price,
                              Brand brand, String volume, String description, String category,
                              String imagePath) {
        setName(requireText(name, "Tên sản phẩm không được để trống."));
        setPrice(Objects.requireNonNull(price, "Giá sản phẩm không được để trống."));
        this.productCode = requireText(productCode, "Mã sản phẩm không được để trống.");
        assignBrand(Objects.requireNonNull(brand, "Thương hiệu không được để trống."));
        this.volume = normalizeOptional(volume);
        this.description = normalizeOptional(description);
        setImagePath(imagePath);
        getCategories().stream().toList().forEach(this::removeCategory);
        addCategory(requireText(category, "Danh mục không được để trống."));
    }

    public void assignBrand(Brand brand) {
        this.brandEntity = Objects.requireNonNull(brand, "Thương hiệu không được để trống.");
        this.legacyBrand = brand.getName();
    }

    public void discontinue() { this.status = ProductStatus.DISCONTINUED; }
    public String getProductCode() { return productCode; }
    public String getBrand() { return brandEntity == null ? legacyBrand : brandEntity.getName(); }
    public Brand getBrandEntity() { return brandEntity; }
    public String getVolume() { return volume; }
    public String getDescription() { return description; }
    public String getImagePath() {
        return imagePath == null || imagePath.isBlank() ? "/images/products/placeholder.svg" : imagePath;
    }
    public void setImagePath(String imagePath) {
        this.imagePath = imagePath == null || imagePath.isBlank() ? "/images/products/placeholder.svg" : imagePath.trim();
    }
    public ProductStatus getStatus() { return status; }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(message);
        return value.trim();
    }
    private static String normalizeOptional(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}