package com.treatsbydi.catalog.repository;

import com.treatsbydi.catalog.entity.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<ProductEntity, Long> {

    List<ProductEntity> findByAvailableTrueOrderByIdAsc();
}
