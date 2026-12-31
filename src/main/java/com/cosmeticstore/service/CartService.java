package com.cosmeticstore.service;

import com.cosmeticstore.dto.SellableProduct;
import com.cosmeticstore.exception.SaleException;
import com.cosmeticstore.model.CosmeticProduct;
import com.cosmeticstore.model.ProductStatus;
import org.salespointframework.order.Cart;
import org.salespointframework.order.CartItem;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Các thao tác trên giỏ hàng. Bản thân giỏ và việc tính tiền do {@link Cart} của Salespoint đảm nhiệm. */
@Service
public class CartService {

    private static final int MAX_SEARCH_RESULTS = 24;

    private final CosmeticProductService products;
    private final InventoryService inventory;

    public CartService(CosmeticProductService products, InventoryService inventory) {
        this.products = products;
        this.inventory = inventory;
    }

    /** Tìm sản phẩm đang kinh doanh theo tên, mã hoặc danh mục; sản phẩm còn hàng được xếp trước. */
    @Transactional(readOnly = true)
    public List<SellableProduct> findSellable(String query, String category) {
        Map<String, Integer> stock = inventory.sellableStockByProductCode();
        return products.search(query, category, null).stream()
                .filter(product -> product.getStatus() == ProductStatus.ACTIVE)
                .map(product -> new SellableProduct(product, stock.getOrDefault(product.getProductCode(), 0)))
                .sorted(Comparator.comparing(row -> row.stock() == 0))
                .limit(MAX_SEARCH_RESULTS)
                .toList();
    }

    /** Thêm sản phẩm; nếu đã có trong giỏ thì cộng dồn số lượng. */
    @Transactional(readOnly = true)
    public void add(Cart cart, String productCode, int quantity) {
        requirePositive(quantity);
        CosmeticProduct product = requireActive(products.findByCode(productCode));
        long newQuantity = (long) quantityOf(cart, product) + quantity;
        requireStock(product, newQuantity);
        cart.addOrUpdateItem(product, (long) quantity);
    }

    /** Đặt lại số lượng của một dòng trong giỏ. */
    @Transactional(readOnly = true)
    public void changeQuantity(Cart cart, String itemId, int quantity) {
        requirePositive(quantity);
        CartItem item = cart.getItem(itemId)
                .orElseThrow(() -> new SaleException("Sản phẩm không còn trong giỏ hàng."));
        CosmeticProduct product = (CosmeticProduct) item.getProduct();
        requireStock(product, quantity);
        // Cart của Salespoint cộng dồn, nên truyền vào phần chênh lệch.
        cart.addOrUpdateItem(product, (long) quantity - quantityOf(cart, product));
    }

    /** Bỏ một dòng khỏi giỏ. */
    public void remove(Cart cart, String itemId) {
        cart.removeItem(itemId);
    }

    static CosmeticProduct requireActive(CosmeticProduct product) {
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new SaleException("Sản phẩm " + product.getName() + " đã ngừng kinh doanh.");
        }
        return product;
    }

    private void requireStock(CosmeticProduct product, long quantity) {
        int stock = inventory.sellableStockByProductCode().getOrDefault(product.getProductCode(), 0);
        if (quantity > stock) {
            throw new SaleException("Sản phẩm " + product.getName() + " chỉ còn " + stock + " sản phẩm bán được.");
        }
    }

    private static void requirePositive(int quantity) {
        if (quantity <= 0) throw new SaleException("Số lượng phải là số nguyên dương.");
    }

    private static int quantityOf(Cart cart, CosmeticProduct product) {
        return cart.getQuantity(product).getAmount().intValueExact();
    }
}
