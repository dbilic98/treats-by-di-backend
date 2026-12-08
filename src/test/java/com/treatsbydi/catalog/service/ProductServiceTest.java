package com.treatsbydi.catalog.service;

import com.treatsbydi.catalog.dto.ProductResponse;
import com.treatsbydi.catalog.entity.ProductEntity;
import com.treatsbydi.catalog.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private ProductEntity entity(Long id, String name, BigDecimal price, int grams, boolean available) {
        ProductEntity e = new ProductEntity();
        e.setId(id);
        e.setName(name);
        e.setDescription("desc");
        e.setPrice(price);
        e.setPackageWeightGrams(grams);
        e.setAvailable(available);
        return e;
    }

    @Test
    void listAvailableProducts_returnsOnlyAvailableOrderedByIdAscMappedToDto() {
        ProductEntity p1 = entity(1L, "A", new BigDecimal("13.00"), 500, true);
        ProductEntity p2 = entity(2L, "B", new BigDecimal("16.00"), 500, true);
        when(productRepository.findByAvailableTrueOrderByIdAsc()).thenReturn(List.of(p1, p2));

        List<ProductResponse> result = productService.listAvailableProducts();

        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).getId());
        assertEquals("A", result.get(0).getName());
        assertEquals(new BigDecimal("13.00"), result.get(0).getPrice());
        assertEquals(500, result.get(0).getPackageWeight());
        assertTrue(result.get(0).getAvailable());
        assertEquals(2L, result.get(1).getId());
    }

    @Test
    void listAvailableProducts_returnsEmptyListWhenNoneAvailable() {
        when(productRepository.findByAvailableTrueOrderByIdAsc()).thenReturn(List.of());
        List<ProductResponse> result = productService.listAvailableProducts();
        assertTrue(result.isEmpty());
    }

    @Test
    void getAvailableProductById_returnsProductWhenAvailable() {
        ProductEntity p = entity(1L, "A", new BigDecimal("13.00"), 500, true);
        when(productRepository.findById(1L)).thenReturn(Optional.of(p));

        ProductResponse result = productService.getAvailableProductById(1L);

        assertEquals(1L, result.getId());
        assertEquals("A", result.getName());
    }

    @Test
    void getAvailableProductById_throwsNotFoundWhenMissing() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> productService.getAvailableProductById(99L));
    }

    @Test
    void getAvailableProductById_throwsNotFoundWhenUnavailable() {
        ProductEntity p = entity(1L, "A", new BigDecimal("13.00"), 500, false);
        when(productRepository.findById(1L)).thenReturn(Optional.of(p));
        assertThrows(ResponseStatusException.class, () -> productService.getAvailableProductById(1L));
    }
}
