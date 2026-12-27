package com.cosmeticstore.repository;

import com.cosmeticstore.model.CosmeticProduct;
import org.salespointframework.catalog.Catalog;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

/** Catalog Salespoint được định kiểu cho CosmeticProduct, cộng truy vấn theo mã sản phẩm. */
public interface CosmeticProductCatalog extends Catalog<CosmeticProduct>, JpaSpecificationExecutor<CosmeticProduct> {

    Optional<CosmeticProduct> findByProductCode(String productCode);

}
