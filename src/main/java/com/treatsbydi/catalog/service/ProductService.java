package com.treatsbydi.catalog.service;

import com.treatsbydi.catalog.dto.ProductResponse;
import com.treatsbydi.catalog.entity.ProductEntity;
import com.treatsbydi.catalog.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<ProductResponse> listAvailableProducts() {
        return productRepository.findByAvailableTrueOrderByIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    public ProductResponse getAvailableProductById(Long id) {
        ProductEntity entity = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found."));
        if (!Boolean.TRUE.equals(entity.getAvailable())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found.");
        }
        return toResponse(entity);
    }

    private ProductResponse toResponse(ProductEntity entity) {
        return new ProductResponse(
                entity.getId(),
                entity.getName(),
                entity.getDescription(),
                entity.getPrice(),
                entity.getPackageWeightGrams(),
                entity.getAvailable()
        );
    }
}
