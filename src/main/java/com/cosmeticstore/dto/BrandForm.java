package com.cosmeticstore.dto;

import com.cosmeticstore.model.Brand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class BrandForm {
    @NotBlank(message = "Vui lòng nhập mã thương hiệu.")
    @Size(max = 32, message = "Mã thương hiệu tối đa 32 ký tự.")
    @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9._-]*", message = "Mã chỉ gồm chữ, số, dấu chấm, gạch ngang hoặc gạch dưới.")
    private String code;

    @NotBlank(message = "Vui lòng nhập tên thương hiệu.")
    @Size(max = 100, message = "Tên thương hiệu tối đa 100 ký tự.")
    private String name;

    @Size(max = 100, message = "Quốc gia tối đa 100 ký tự.")
    private String country;

    @Size(max = 2000, message = "Mô tả tối đa 2000 ký tự.")
    private String description;

    public static BrandForm from(Brand brand) {
        BrandForm form = new BrandForm();
        form.code = brand.getCode(); form.name = brand.getName();
        form.country = brand.getCountry(); form.description = brand.getDescription();
        return form;
    }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}