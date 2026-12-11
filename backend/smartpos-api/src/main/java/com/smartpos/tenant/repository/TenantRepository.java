package com.smartpos.tenant.repository;

import com.smartpos.tenant.entity.TenantEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TenantRepository extends JpaRepository<TenantEntity, UUID> {
    Optional<TenantEntity> findBySlug(String slug);

    Optional<TenantEntity> findByEmail(String email);

    boolean existsBySlug(String slug);

    boolean existsByEmail(String email);

    boolean existsBySlugAndIdNot(String slug, UUID id);

    boolean existsByEmailAndIdNot(String email, UUID id);
}
