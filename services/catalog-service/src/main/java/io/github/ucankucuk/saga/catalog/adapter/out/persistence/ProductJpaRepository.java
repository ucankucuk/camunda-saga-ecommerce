package io.github.ucankucuk.saga.catalog.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface ProductJpaRepository extends JpaRepository<ProductJpaEntity, UUID> {

    boolean existsBySku(String sku);
}
