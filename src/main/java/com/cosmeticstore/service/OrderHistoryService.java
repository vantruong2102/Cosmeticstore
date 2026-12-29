package com.cosmeticstore.service;

import com.cosmeticstore.dto.BatchAllocation;
import com.cosmeticstore.dto.OrderDetail;
import com.cosmeticstore.dto.OrderListItem;
import com.cosmeticstore.exception.OrderNotFoundException;
import com.cosmeticstore.model.SaleAllocation;
import com.cosmeticstore.repository.SaleAllocationRepository;
import org.salespointframework.order.Order;
import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.order.OrderLine;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Tra cứu đơn hàng theo quyền: quản lý xem mọi đơn, nhân viên chỉ xem đơn do mình bán. */
@Service
public class OrderHistoryService {

    private static final Role MANAGER = Role.of("MANAGER");

    private final OrderManagement<Order> orders;
    private final SaleAllocationRepository allocations;
    private final UserAccountManagement accounts;

    public OrderHistoryService(OrderManagement<Order> orders, SaleAllocationRepository allocations,
                               UserAccountManagement accounts) {
        this.orders = orders;
        this.allocations = allocations;
        this.accounts = accounts;
    }

    /** Danh sách đơn mới nhất trước, có thể lọc theo phần đầu của mã đơn. */
    @Transactional(readOnly = true)
    public Page<OrderListItem> search(UserAccount viewer, String orderCode, Pageable pageable) {
        String prefix = orderCode == null ? "" : orderCode.trim().toLowerCase(Locale.ROOT);
        List<Order> visible = (viewer.hasRole(MANAGER)
                ? orders.findAll(Pageable.unpaged()).getContent()
                : orders.findBy(viewer).toList()).stream()
                .filter(order -> order.getId().toString().startsWith(prefix))
                .sorted(Comparator.comparing(Order::getDateCreated).reversed())
                .toList();

        int from = (int) Math.min(pageable.getOffset(), visible.size());
        int to = Math.min(from + pageable.getPageSize(), visible.size());
        return new PageImpl<>(visible.subList(from, to).stream().map(this::toListItem).toList(),
                pageable, visible.size());
    }

    /** Chi tiết một đơn; đơn của người khác được xem như không tồn tại để không lộ thông tin. */
    @Transactional(readOnly = true)
    public OrderDetail findById(UserAccount viewer, String orderId) {
        Order order = orders.get(OrderIdentifier.of(orderId))
                .filter(it -> viewer.hasRole(MANAGER) || it.getUserAccountIdentifier().equals(viewer.getId()))
                .orElseThrow(OrderNotFoundException::new);
        List<SaleAllocation> sold = allocations.findByOrderIdOrderByIdAsc(orderId);
        return new OrderDetail(toListItem(order),
                order.getOrderLines().stream().map(line -> toLine(line, sold)).toList());
    }

    private OrderListItem toListItem(Order order) {
        String seller = accounts.get(order.getUserAccountIdentifier())
                .map(UserAccount::getUsername).orElse("(không còn tài khoản)");
        String status = switch (order.getOrderStatus()) {
            case OPEN -> "Đang mở";
            case PAID -> "Đã thanh toán";
            case COMPLETED -> "Hoàn tất";
            case CANCELED -> "Đã hủy";
        };
        return new OrderListItem(order.getId().toString(), order.getDateCreated(), seller, status,
                order.getOrderLines().getTotal().getNumber().numberValue(BigDecimal.class));
    }

    private static OrderDetail.Line toLine(OrderLine line, List<SaleAllocation> sold) {
        List<SaleAllocation> own = sold.stream()
                .filter(it -> it.getProductId().equals(line.getProductIdentifier().toString())).toList();
        return new OrderDetail.Line(
                own.isEmpty() ? "" : own.getFirst().getProductCode(),
                line.getProductName(),
                own.isEmpty() ? null : own.getFirst().getUnitPrice(),
                line.getQuantity().getAmount().intValueExact(),
                line.getPrice().getNumber().numberValue(BigDecimal.class),
                own.stream().map(it -> new BatchAllocation(it.getBatchCode(), it.getExpiresAt(), it.getQuantity()))
                        .toList());
    }
}
