package com.cosmeticstore.service;

import com.cosmeticstore.dto.BatchAllocation;
import com.cosmeticstore.exception.SaleException;
import com.cosmeticstore.model.CosmeticProduct;
import com.cosmeticstore.model.SaleAllocation;
import com.cosmeticstore.repository.CosmeticProductCatalog;
import com.cosmeticstore.repository.SaleAllocationRepository;
import org.javamoney.moneta.Money;
import org.salespointframework.order.Cart;
import org.salespointframework.order.CartItem;
import org.salespointframework.order.Order;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.payment.Cash;
import org.salespointframework.useraccount.UserAccount;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

/**
 * Điểm vào duy nhất của nghiệp vụ xác nhận bán hàng (mẫu Facade).
 *
 * <p>Controller chỉ gọi {@link #checkout}; lớp này phối hợp giỏ hàng, đơn hàng của Salespoint và kho theo lô
 * trong cùng một transaction. Bất kỳ bước nào lỗi thì đơn không được lưu và tồn kho không bị trừ.</p>
 */
@Service
public class SaleService {

    private final CosmeticProductCatalog products;
    private final InventoryService inventory;
    private final OrderManagement<Order> orders;
    private final SaleAllocationRepository allocations;

    public SaleService(CosmeticProductCatalog products, InventoryService inventory,
                       OrderManagement<Order> orders, SaleAllocationRepository allocations) {
        this.products = products;
        this.inventory = inventory;
        this.orders = orders;
        this.allocations = allocations;
    }

    /** Kết quả bán hàng trả về cho giao diện. */
    public record Receipt(String orderId, BigDecimal total, BigDecimal change) {
    }

    /**
     * Xác nhận bán các sản phẩm trong giỏ bằng tiền mặt mô phỏng. Giỏ hàng không bị thay đổi, nơi gọi tự xóa
     * giỏ sau khi phương thức kết thúc thành công.
     *
     * @throws SaleException khi giỏ rỗng, sản phẩm hoặc giá không còn hợp lệ, thiếu tồn kho hay thiếu tiền
     */
    @Transactional
    public Receipt checkout(Cart cart, UserAccount seller, BigDecimal cashReceived) {
        if (cart.isEmpty()) throw new SaleException("Giỏ hàng đang trống.");

        Order order = new Order(seller.getId(), Cash.CASH);
        // Order.getTotal() của Salespoint cộng thêm 0 EUR khi đơn không có phụ phí, gây lỗi lệch tiền tệ với VND.
        order.addChargeLine(Money.of(0, "VND"), "Không có phụ phí");

        // Luôn khóa lô theo thứ tự mã sản phẩm để hai giao dịch đồng thời không khóa chéo nhau.
        List<CartItem> items = cart.stream()
                .sorted(Comparator.comparing(item -> ((CosmeticProduct) item.getProduct()).getProductCode()))
                .toList();
        for (CartItem item : items) {
            CosmeticProduct product = reloadAndVerify(item);
            int quantity = item.getQuantity().getAmount().intValueExact();
            order.addOrderLine(product, item.getQuantity());
            for (BatchAllocation batch : deduct(product, quantity)) {
                allocations.save(new SaleAllocation(order.getId().toString(), product, batch));
            }
        }

        // Tổng tiền tính lại từ các dòng hàng ở máy chủ, không nhận từ giao diện.
        BigDecimal total = order.getOrderLines().getTotal().getNumber().numberValue(BigDecimal.class);
        if (cashReceived == null || cashReceived.compareTo(total) < 0) {
            throw new SaleException("Tiền khách đưa chưa đủ để thanh toán.");
        }

        orders.payOrder(order);      // OPEN -> PAID
        orders.completeOrder(order); // PAID -> COMPLETED
        return new Receipt(order.getId().toString(), total, cashReceived.subtract(total));
    }

    /** Giỏ hàng nằm trong session nên phải đọc lại sản phẩm để kiểm tra trạng thái và giá hiện tại. */
    private CosmeticProduct reloadAndVerify(CartItem item) {
        CosmeticProduct product = products.findById(item.getProduct().getId())
                .orElseThrow(() -> new SaleException("Sản phẩm " + item.getProductName() + " không còn tồn tại."));
        CartService.requireActive(product);
        if (!product.getPrice().isPositive()) {
            throw new SaleException("Giá bán của " + product.getName() + " không hợp lệ.");
        }
        if (!product.getPrice().isEqualTo(item.getProduct().getPrice())) {
            throw new SaleException("Giá của " + product.getName()
                    + " vừa thay đổi. Hãy xóa khỏi giỏ và thêm lại để cập nhật giá.");
        }
        return product;
    }

    private List<BatchAllocation> deduct(CosmeticProduct product, int quantity) {
        try {
            return inventory.deductByFefo(product.getProductCode(), quantity);
        } catch (IllegalArgumentException exception) {
            throw new SaleException(product.getName() + ": " + exception.getMessage());
        }
    }
}
