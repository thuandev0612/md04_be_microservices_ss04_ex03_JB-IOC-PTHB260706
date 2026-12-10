package com.example.productservice.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductRequestDTO(
        @NotBlank(message = "Tên sản phẩm không được để trống.")
        @Size(max = 255, message = "Tên sản phẩm không được vượt quá 255 ký tự.")
        String name,

        @NotNull(message = "Vui lòng nhập giá sản phẩm.")
        @Min(value = 1, message = "Giá phải lớn hơn hoặc bằng 1.")
        @Digits(integer = 17, fraction = 2, message = "Giá có tối đa 17 chữ số phần nguyên và 2 chữ số thập phân.")
        BigDecimal price,

        @NotNull(message = "Vui lòng nhập số lượng tồn kho.")
        @Min(value = 0, message = "Số lượng tồn kho phải lớn hơn hoặc bằng 0.")
        Integer stockQuantity) {
}
