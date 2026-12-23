package com.maakehaathkeladdu.repo;

import com.maakehaathkeladdu.model.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VariantRepository extends JpaRepository<ProductVariant, Long> {
}
