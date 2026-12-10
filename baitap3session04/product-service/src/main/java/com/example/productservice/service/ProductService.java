package com.example.productservice.service;

import com.example.productservice.dto.ProductRequestDTO;
import com.example.productservice.dto.ProductResponseDTO;
import com.example.productservice.entity.Product;
import com.example.productservice.exception.ProductNotFoundException;
import com.example.productservice.repository.ProductRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {
    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    @Transactional
    public ProductResponseDTO create(ProductRequestDTO request) {
        Product product = new Product(request.name(), request.price(), request.stockQuantity());
        return ProductResponseDTO.from(products.save(product));
    }

    @Transactional(readOnly = true)
    public ProductResponseDTO getById(long id) {
        return products.findById(id)
                .map(ProductResponseDTO::from)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<ProductResponseDTO> listAll() {
        return products.findAllByOrderByIdAsc().stream().map(ProductResponseDTO::from).toList();
    }
}
