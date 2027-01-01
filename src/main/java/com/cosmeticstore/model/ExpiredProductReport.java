package com.cosmeticstore.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/** Báo cáo của nhân viên về lô hàng đã hết hạn, để quản lý xử lý trạng thái kinh doanh. */
@Entity
@Table(name = "expired_product_reports")
public class ExpiredProductReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private InventoryBatch batch;

    @Column(name = "reported_by", nullable = false, length = 100)
    private String reportedBy;

    @Column(name = "reported_at", nullable = false)
    private LocalDateTime reportedAt;

    @Column(name = "resolved_by", length = 100)
    private String resolvedBy;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    protected ExpiredProductReport() { }

    public ExpiredProductReport(InventoryBatch batch, String reportedBy) {
        this.batch = batch;
        this.reportedBy = reportedBy;
        this.reportedAt = LocalDateTime.now();
    }

    public void resolve(String manager) {
        if (resolvedAt != null) throw new IllegalStateException("Báo cáo đã được xử lý.");
        this.resolvedBy = manager;
        this.resolvedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public InventoryBatch getBatch() { return batch; }
    public String getReportedBy() { return reportedBy; }
    public LocalDateTime getReportedAt() { return reportedAt; }
    public String getResolvedBy() { return resolvedBy; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public boolean isResolved() { return resolvedAt != null; }
}
