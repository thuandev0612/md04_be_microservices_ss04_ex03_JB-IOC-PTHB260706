package com.example.productservice.dto;

import com.example.productservice.entity.Product;
import java.math.BigDecimal;

public record ProductResponseDTO(Long id, String name, BigDecimal price, Integer stockQuantity) {
    public static ProductResponseDTO from(Product product) {
        return new ProductResponseDTO(product.getId(), product.getName(), product.getPrice(), product.getStockQuantity());
    }
}
