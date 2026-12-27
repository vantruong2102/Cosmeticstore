package com.cosmeticstore.repository;

import com.cosmeticstore.model.Brand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BrandRepository extends JpaRepository<Brand, Long> {
    Optional<Brand> findByCodeIgnoreCase(String code);
    Optional<Brand> findByNormalizedName(String normalizedName);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
    boolean existsByNormalizedNameAndIdNot(String normalizedName, Long id);
}