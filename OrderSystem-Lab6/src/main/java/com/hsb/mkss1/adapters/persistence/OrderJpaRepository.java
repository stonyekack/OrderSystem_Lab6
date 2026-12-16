package com.hsb.mkss1.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data JPA repository (technology detail, only used by OrderRepositoryAdapter). */
public interface OrderJpaRepository extends JpaRepository<OrderJpaEntity, Long> {
}
