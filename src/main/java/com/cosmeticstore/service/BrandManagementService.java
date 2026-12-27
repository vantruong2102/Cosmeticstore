package com.cosmeticstore.service;

import com.cosmeticstore.dto.BrandForm;
import com.cosmeticstore.dto.BrandListItem;
import com.cosmeticstore.exception.DuplicateBrandException;
import com.cosmeticstore.model.Brand;
import com.cosmeticstore.model.CosmeticProduct;
import com.cosmeticstore.repository.BrandRepository;
import com.cosmeticstore.repository.CosmeticProductCatalog;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BrandManagementService {
    private final BrandRepository brands;
    private final CosmeticProductCatalog products;

    public BrandManagementService(BrandRepository brands, CosmeticProductCatalog products) {
        this.brands = brands; this.products = products;
    }

    @Transactional(readOnly = true)
    public List<BrandListItem> search(String query) {
        String keyword = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        Map<Long, Long> counts = products.findAll().stream()
                .filter(p -> p.getBrandEntity() != null)
                .collect(Collectors.groupingBy(p -> p.getBrandEntity().getId(), Collectors.counting()));
        return brands.findAll().stream()
                .filter(b -> keyword.isEmpty() || b.getName().toLowerCase(Locale.ROOT).contains(keyword))
                .sorted(Comparator.comparing(Brand::getName, String.CASE_INSENSITIVE_ORDER))
                .map(b -> new BrandListItem(b, counts.getOrDefault(b.getId(), 0L))).toList();
    }

    @Transactional(readOnly = true)
    public List<Brand> activeBrands() {
        return brands.findAll().stream().filter(Brand::isActive)
                .sorted(Comparator.comparing(Brand::getName, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    @Transactional(readOnly = true)
    public List<Brand> allBrands() {
        return brands.findAll().stream().sorted(Comparator.comparing(Brand::getName, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    @Transactional(readOnly = true)
    public Brand findByCode(String code) {
        return brands.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thương hiệu " + code + "."));
    }

    @Transactional
    public Brand create(BrandForm form) {
        String code = Brand.normalizeCode(form.getCode());
        String name = normalizeDisplayName(form.getName());
        ensureUnique(code, name, null);
        return brands.save(new Brand(code, name, form.getCountry(), form.getDescription()));
    }

    @Transactional
    public Brand update(String code, BrandForm form) {
        Brand brand = findByCode(code);
        String name = normalizeDisplayName(form.getName());
        ensureUnique(brand.getCode(), name, brand.getId());
        brand.updateDetails(name, form.getCountry(), form.getDescription());
        return brands.save(brand);
    }

    @Transactional
    public Brand setActive(String code, boolean active) {
        Brand brand = findByCode(code);
        if (active) brand.activate(); else brand.deactivate();
        return brands.save(brand);
    }

    private void ensureUnique(String code, String name, Long currentId) {
        boolean duplicateCode = currentId == null ? brands.findByCodeIgnoreCase(code).isPresent()
                : brands.existsByCodeIgnoreCaseAndIdNot(code, currentId);
        if (duplicateCode) throw new DuplicateBrandException("code", "Mã thương hiệu đã tồn tại.");
        String normalized = Brand.normalizeName(name);
        boolean duplicateName = currentId == null ? brands.findByNormalizedName(normalized).isPresent()
                : brands.existsByNormalizedNameAndIdNot(normalized, currentId);
        if (duplicateName) throw new DuplicateBrandException("name", "Tên thương hiệu đã tồn tại.");
    }

    private static String normalizeDisplayName(String name) {
        return name.trim().replaceAll("\\s+", " ");
    }
}