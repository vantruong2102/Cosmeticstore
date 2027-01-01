package com.cosmeticstore.repository;

import com.cosmeticstore.model.ExpiredProductReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExpiredProductReportRepository extends JpaRepository<ExpiredProductReport, Long> {
    boolean existsByBatch_IdAndResolvedAtIsNull(Long batchId);
    List<ExpiredProductReport> findAllByResolvedAtIsNullOrderByReportedAtAsc();
}
