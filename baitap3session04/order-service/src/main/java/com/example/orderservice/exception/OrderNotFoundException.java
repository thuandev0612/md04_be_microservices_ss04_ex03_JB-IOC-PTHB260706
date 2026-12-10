package com.example.orderservice.exception;

public class OrderNotFoundException extends RuntimeException {
    public OrderNotFoundException(long id) {
        super("Đơn hàng với ID " + id + " không tồn tại!");
    }
}
