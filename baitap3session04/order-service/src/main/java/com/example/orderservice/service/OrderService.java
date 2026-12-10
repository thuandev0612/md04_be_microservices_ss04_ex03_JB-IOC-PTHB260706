package com.example.orderservice.service;

import com.example.orderservice.client.ProductCatalogClient;
import com.example.orderservice.dto.OrderRequestDTO;
import com.example.orderservice.dto.OrderResponseDTO;
import com.example.orderservice.dto.ProductDTO;
import com.example.orderservice.entity.Order;
import com.example.orderservice.exception.OrderNotFoundException;
import com.example.orderservice.repository.OrderRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final OrderRepository orders;
    private final ProductCatalogClient catalog;

    public OrderService(OrderRepository orders, ProductCatalogClient catalog) {
        this.orders = orders;
        this.catalog = catalog;
    }

    public ProductDTO getProduct(long id) {
        return catalog.getProduct(id);
    }

    public OrderResponseDTO create(OrderRequestDTO request) {
        BigDecimal unitPrice = getProduct(request.productId()).price();
        BigDecimal total = unitPrice.multiply(BigDecimal.valueOf(request.quantity()));
        OffsetDateTime orderDate = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        Order order = new Order(request.customerId(), request.productId(), orderDate, total);
        Order saved = orders.saveAndFlush(order);
        return OrderResponseDTO.from(saved, new OrderResponseDTO.Pricing(unitPrice, request.quantity()));
    }

    @Transactional(readOnly = true)
    public OrderResponseDTO getById(long id) {
        return orders.findById(id).map(OrderResponseDTO::from).orElseThrow(() -> new OrderNotFoundException(id));
    }
}
