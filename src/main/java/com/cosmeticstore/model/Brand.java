package com.cosmeticstore.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.Locale;
import java.util.Objects;

@Entity
@Table(name = "BRAND", uniqueConstraints = {
        @UniqueConstraint(name = "uk_brand_code", columnNames = "code"),
        @UniqueConstraint(name = "uk_brand_normalized_name", columnNames = "normalized_name")
})
public class Brand {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "normalized_name", nullable = false, length = 100)
    private String normalizedName;

    @Column(length = 100)
    private String country;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private boolean active = true;

    protected Brand() {}

    public Brand(String code, String name, String country, String description) {
        this.code = normalizeCode(code);
        updateDetails(name, country, description);
        this.active = true;
    }

    public void updateDetails(String name, String country, String description) {
        this.name = requireText(name, "Tên thương hiệu không được để trống.");
        this.normalizedName = normalizeName(this.name);
        this.country = normalizeOptional(country);
        this.description = normalizeOptional(description);
    }

    public void deactivate() { this.active = false; }
    public void activate() { this.active = true; }
    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getNormalizedName() { return normalizedName; }
    public String getCountry() { return country; }
    public String getDescription() { return description; }
    public boolean isActive() { return active; }

    public static String normalizeName(String name) {
        return requireText(name, "Tên thương hiệu không được để trống.")
                .replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    public static String normalizeCode(String code) {
        return requireText(code, "Mã thương hiệu không được để trống.").toUpperCase(Locale.ROOT);
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(message);
        return value.trim().replaceAll("\\s+", " ");
    }

    private static String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @Override
    public boolean equals(Object other) {
        return this == other || (other instanceof Brand brand && id != null && Objects.equals(id, brand.id));
    }

    @Override
    public int hashCode() { return getClass().hashCode(); }
}