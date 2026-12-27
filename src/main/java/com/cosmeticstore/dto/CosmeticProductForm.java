package com.cosmeticstore.dto;

import com.cosmeticstore.model.CosmeticProduct;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class CosmeticProductForm {
    @NotBlank(message = "Vui lòng nhập mã sản phẩm.")
    @Size(max = 64, message = "Mã sản phẩm tối đa 64 ký tự.")
    @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9._-]*", message = "Mã chỉ gồm chữ, số, dấu chấm, gạch ngang hoặc gạch dưới.")
    private String productCode;
    @NotBlank(message = "Vui lòng nhập tên sản phẩm.")
    @Size(max = 150, message = "Tên sản phẩm tối đa 150 ký tự.")
    private String name;
    @NotBlank(message = "Vui lòng chọn thương hiệu.")
    @Size(max = 32, message = "Mã thương hiệu không hợp lệ.")
    private String brand;
    @NotBlank(message = "Vui lòng chọn hoặc nhập danh mục.")
    @Size(max = 100, message = "Danh mục tối đa 100 ký tự.")
    private String category;
    @NotNull(message = "Vui lòng nhập giá bán.")
    @DecimalMin(value = "0", inclusive = false, message = "Giá bán phải lớn hơn 0.")
    @Digits(integer = 10, fraction = 2, message = "Giá bán tối đa 10 chữ số và 2 chữ số thập phân.")
    private BigDecimal price;
    @Size(max = 32, message = "Dung tích tối đa 32 ký tự.")
    @Pattern(regexp = "(?i)^(?:\\s*|\\d+(?:[.,]\\d+)?\\s*(?:ml|l|g|kg|oz))$", message = "Dung tích nhập theo dạng 50ml, 100g hoặc 0.5l.")
    private String volume;
    @Size(max = 2000, message = "Mô tả tối đa 2000 ký tự.")
    private String description;
    @Size(max = 255, message = "Đường dẫn ảnh tối đa 255 ký tự.")
    @Pattern(regexp = "(?i)^(?:\\s*|/images/products/[A-Za-z0-9_-]+\\.(jpg|jpeg|png|webp|svg)|https://images\\.pexels\\.com/photos/[0-9]+/[^\\s]+)$", message = "Ảnh phải là URL HTTPS hợp lệ từ images.pexels.com.")
    private String imagePath = "/images/products/placeholder.svg";

    public static CosmeticProductForm from(CosmeticProduct product) {
        CosmeticProductForm form = new CosmeticProductForm();
        form.productCode = product.getProductCode(); form.name = product.getName();
        form.brand = product.getBrandEntity() == null ? "" : product.getBrandEntity().getCode();
        form.category = product.getCategories().stream().findFirst().orElse("");
        form.price = product.getPrice().getNumber().numberValue(BigDecimal.class);
        form.volume = product.getVolume(); form.description = product.getDescription(); form.imagePath = product.getImagePath();
        return form;
    }
    public String getProductCode() { return productCode; }
    public void setProductCode(String value) { productCode = value; }
    public String getName() { return name; }
    public void setName(String value) { name = value; }
    public String getBrand() { return brand; }
    public void setBrand(String value) { brand = value; }
    public String getCategory() { return category; }
    public void setCategory(String value) { category = value; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal value) { price = value; }
    public String getVolume() { return volume; }
    public void setVolume(String value) { volume = value; }
    public String getDescription() { return description; }
    public void setDescription(String value) { description = value; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String value) { imagePath = value; }
}