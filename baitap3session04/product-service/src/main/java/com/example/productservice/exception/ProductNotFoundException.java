package com.example.productservice.exception;

public class ProductNotFoundException extends RuntimeException {
    public ProductNotFoundException(long id) {
        super("Sản phẩm với ID " + id + " không tồn tại!");
    }
}
