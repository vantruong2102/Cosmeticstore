package com.cosmeticstore.repository;

import com.cosmeticstore.model.CosmeticProduct;
import com.cosmeticstore.model.InventoryBatch;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InventoryBatchRepository extends JpaRepository<InventoryBatch, Long> {
    boolean existsByBatchCodeIgnoreCase(String batchCode);

    @Override
    @EntityGraph(attributePaths = "stock", type = EntityGraph.EntityGraphType.LOAD)
    List<InventoryBatch> findAll();

    @EntityGraph(attributePaths = "stock", type = EntityGraph.EntityGraphType.LOAD)
    List<InventoryBatch> findAllByOrderByExpiresAtAscReceivedAtAscBatchCodeAsc();

    /**
     * Khóa mọi lô của sản phẩm theo thứ tự FEFO. Chỉ khóa bảng lô, không join bảng tồn: số lượng được đọc sau
     * khi đã giữ khóa nên luôn là giá trị mới nhất, kể cả khi có giao dịch khác vừa bán cùng sản phẩm.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from InventoryBatch b where b.product = :product " +
            "order by b.expiresAt asc, b.receivedAt asc, b.id asc")
    List<InventoryBatch> findForFefoUpdate(@Param("product") CosmeticProduct product);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from InventoryBatch b where b.id = :id")
    Optional<InventoryBatch> findByIdForUpdate(@Param("id") Long id);
}
