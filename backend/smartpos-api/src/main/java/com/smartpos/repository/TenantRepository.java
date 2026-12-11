package com.smartpos.repository;

import com.smartpos.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TenantRepository extends JpaRepository<Tenant, UUID> {
    Optional<Tenant> findBySlug(String slug);

    Optional<Tenant> findByEmail(String email);

    boolean existsBySlug(String slug);

    boolean existsByEmail(String email);

    boolean existsBySlugAndIdNot(String slug, UUID id);

    boolean existsByEmailAndIdNot(String email, UUID id);
}
