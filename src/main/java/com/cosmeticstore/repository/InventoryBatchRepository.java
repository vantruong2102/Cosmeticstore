package com.cosmeticstore.repository;

import com.cosmeticstore.model.CosmeticProduct;
import com.cosmeticstore.model.InventoryBatch;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InventoryBatchRepository extends JpaRepository<InventoryBatch, Long> {
    boolean existsByBatchCodeIgnoreCase(String batchCode);

    List<InventoryBatch> findAllByOrderByExpiresAtAscReceivedAtAscBatchCodeAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from InventoryBatch b where b.product = :product and b.availableQuantity > 0 " +
            "order by b.expiresAt asc, b.receivedAt asc, b.id asc")
    List<InventoryBatch> findAvailableForFefo(@Param("product") CosmeticProduct product);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from InventoryBatch b where b.id = :id")
    Optional<InventoryBatch> findByIdForUpdate(@Param("id") Long id);
}
