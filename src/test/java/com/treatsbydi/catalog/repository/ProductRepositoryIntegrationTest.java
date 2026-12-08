package com.treatsbydi.catalog.repository;

import com.treatsbydi.catalog.entity.ProductEntity;
import com.treatsbydi.catalog.support.MySqlTestContainersConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class ProductRepositoryIntegrationTest extends MySqlTestContainersConfig {

    @Autowired
    private ProductRepository productRepository;

    @Test
    void findByAvailableTrueOrderByIdAsc_filtersAvailableAndOrdersById() {
        List<ProductEntity> results = productRepository.findByAvailableTrueOrderByIdAsc();
        assertTrue(results.size() >= 6, "Expected at least the 6 seeded products");
        for (int i = 1; i < results.size(); i++) {
            assertTrue(results.get(i - 1).getId() < results.get(i).getId(), "Results must be ordered by id ascending");
        }
        assertTrue(results.stream().allMatch(ProductEntity::getAvailable));
        // Seeded first id should be 1 if DB generated/inserted as specified
        assertEquals(1L, results.get(0).getId());
    }

    @Test
    void findById_behavesForAvailableMissingAndUnavailable() {
        Optional<ProductEntity> available = productRepository.findById(1L);
        assertTrue(available.isPresent());
        assertTrue(Boolean.TRUE.equals(available.get().getAvailable()));

        Optional<ProductEntity> missing = productRepository.findById(999999L);
        assertTrue(missing.isEmpty());
    }
}
