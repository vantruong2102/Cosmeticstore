package com.cosmeticstore.service;

import com.cosmeticstore.dto.CosmeticProductForm;
import com.cosmeticstore.exception.DuplicateProductCodeException;
import com.cosmeticstore.exception.ProductNotFoundException;
import com.cosmeticstore.model.Brand;
import com.cosmeticstore.model.CosmeticProduct;
import com.cosmeticstore.repository.BrandRepository;
import com.cosmeticstore.repository.CosmeticProductCatalog;
import org.javamoney.moneta.Money;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class CosmeticProductService {
    private final CosmeticProductCatalog catalog;
    private final BrandRepository brands;

    public CosmeticProductService(CosmeticProductCatalog catalog, BrandRepository brands) {
        this.catalog = catalog; this.brands = brands;
    }

    @Transactional(readOnly = true)
    public List<CosmeticProduct> search(String query, String category, String brandCode) {
        String keyword = normalizeFilter(query), selectedCategory = normalizeFilter(category), selectedBrand = normalizeFilter(brandCode);
        Specification<CosmeticProduct> filters = (root, criteriaQuery, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (keyword != null) {
                String pattern = "%" + escapeLike(keyword.toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(cb.like(cb.lower(root.<String>get("name")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("productCode")), pattern, '\\')));
            }
            if (selectedCategory != null) {
                predicates.add(cb.equal(root.join("categories"), selectedCategory));
                criteriaQuery.distinct(true);
            }
            if (selectedBrand != null) {
                var brandJoin = root.join("brandEntity");
                predicates.add(cb.equal(cb.lower(brandJoin.<String>get("code")), selectedBrand.toLowerCase(Locale.ROOT)));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return catalog.findAll(filters, Sort.by(Sort.Direction.ASC, "name"));
    }

    @Transactional(readOnly = true)
    public List<String> availableCategories() {
        return catalog.findAll().stream().flatMap(product -> product.getCategories().stream())
                .filter(value -> value != null && !value.isBlank()).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    @Transactional(readOnly = true)
    public List<Brand> availableBrands() {
        return brands.findAll().stream().sorted((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.getName(), b.getName())).toList();
    }

    @Transactional(readOnly = true)
    public List<Brand> activeBrands() {
        return brands.findAll().stream().filter(Brand::isActive)
                .sorted((a, b) -> String.CASE_INSENSITIVE_ORDER.compare(a.getName(), b.getName())).toList();
    }

    @Transactional(readOnly = true)
    public CosmeticProduct findByCode(String productCode) {
        return catalog.findByProductCode(normalizeCode(productCode)).orElseThrow(() -> new ProductNotFoundException(productCode));
    }

    @Transactional
    public CosmeticProduct create(CosmeticProductForm form) {
        String code = normalizeCode(form.getProductCode());
        ensureCodeAvailable(code, null);
        Brand brand = requireActiveBrand(form.getBrand());
        CosmeticProduct product = new CosmeticProduct(code, form.getName().trim(), money(form.getPrice()), brand.getName(),
                form.getVolume(), form.getDescription(), form.getCategory().trim());
        product.assignBrand(brand);
        product.setImagePath(form.getImagePath());
        return catalog.save(product);
    }

    @Transactional
    public CosmeticProduct update(String currentCode, CosmeticProductForm form) {
        CosmeticProduct product = findByCode(currentCode);
        String newCode = normalizeCode(form.getProductCode());
        ensureCodeAvailable(newCode, product);
        Brand brand = requireActiveBrand(form.getBrand());
        product.updateDetails(newCode, form.getName().trim(), money(form.getPrice()), brand,
                form.getVolume(), form.getDescription(), form.getCategory().trim(), form.getImagePath());
        return catalog.save(product);
    }

    @Transactional
    public CosmeticProduct discontinue(String productCode) {
        CosmeticProduct product = findByCode(productCode); product.discontinue(); return catalog.save(product);
    }

    private Brand requireActiveBrand(String code) {
        if (code == null || code.isBlank()) throw new IllegalArgumentException("Vui lòng chọn thương hiệu.");
        Brand brand = brands.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new IllegalArgumentException("Thương hiệu được chọn không tồn tại."));
        if (!brand.isActive()) throw new IllegalArgumentException("Không thể gán thương hiệu đã ngừng hoạt động cho sản phẩm.");
        return brand;
    }

    private void ensureCodeAvailable(String productCode, CosmeticProduct current) {
        catalog.findByProductCode(productCode)
                .filter(existing -> current == null || !existing.getId().equals(current.getId()))
                .ifPresent(existing -> { throw new DuplicateProductCodeException(productCode); });
    }
    private static String normalizeCode(String code) { return code.trim().toUpperCase(Locale.ROOT); }
    private static String normalizeFilter(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private static String escapeLike(String value) { return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_"); }
    private static Money money(BigDecimal value) { return Money.of(value, "VND"); }
}