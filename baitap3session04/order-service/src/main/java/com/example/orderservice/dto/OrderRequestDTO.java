package com.example.orderservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderRequestDTO(
        @NotNull(message = "Vui lòng nhập ID khách hàng.")
        @Positive(message = "ID khách hàng phải lớn hơn 0.")
        Long customerId,

        @NotNull(message = "Vui lòng nhập ID sản phẩm.")
        @Positive(message = "ID sản phẩm phải lớn hơn 0.")
        Long productId,

        @NotNull(message = "Vui lòng nhập số lượng.")
        @Positive(message = "Số lượng phải lớn hơn 0.")
        Integer quantity) {
}
