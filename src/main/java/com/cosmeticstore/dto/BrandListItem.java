package com.cosmeticstore.dto;

import com.cosmeticstore.model.Brand;

public record BrandListItem(Brand brand, long productCount) {}