package io.github.ucankucuk.saga.inventory.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface StockItemJpaRepository extends JpaRepository<StockItemJpaEntity, UUID> {}
