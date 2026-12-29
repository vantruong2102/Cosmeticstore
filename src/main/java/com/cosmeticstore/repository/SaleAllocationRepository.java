package com.cosmeticstore.repository;

import com.cosmeticstore.model.SaleAllocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Truy xuất thông tin lô đã xuất của từng đơn hàng. */
public interface SaleAllocationRepository extends JpaRepository<SaleAllocation, Long> {

    List<SaleAllocation> findByOrderIdOrderByIdAsc(String orderId);
}
