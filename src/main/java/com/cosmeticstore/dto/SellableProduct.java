package com.cosmeticstore.dto;

import com.cosmeticstore.model.CosmeticProduct;

/** Sản phẩm đang kinh doanh kèm số lượng còn bán được, dùng cho màn hình bán hàng. */
public record SellableProduct(CosmeticProduct product, int stock) {
}
