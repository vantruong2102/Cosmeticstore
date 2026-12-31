package com.cosmeticstore.repository;

import com.cosmeticstore.model.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Truy xuất lịch sử nhập và điều chỉnh tồn kho. */
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    Page<StockMovement> findByBatchCodeContainingIgnoreCaseOrProductCodeContainingIgnoreCase(
            String batchCode, String productCode, Pageable pageable);
}
