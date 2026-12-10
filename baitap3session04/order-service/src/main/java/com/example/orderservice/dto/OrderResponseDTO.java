package com.example.orderservice.dto;

import com.example.orderservice.entity.Order;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record OrderResponseDTO(
        Long id,
        Long customerId,
        Long productId,
        OffsetDateTime orderDate,
        BigDecimal totalAmount,
        @JsonInclude(JsonInclude.Include.NON_NULL) Pricing pricing) {

    public record Pricing(BigDecimal unitPrice, int quantity) {
    }

    public static OrderResponseDTO from(Order order) {
        return from(order, null);
    }

    public static OrderResponseDTO from(Order order, Pricing pricing) {
        return new OrderResponseDTO(order.getId(), order.getCustomerId(), order.getProductId(),
                order.getOrderDate(), order.getTotalAmount(), pricing);
    }
}
