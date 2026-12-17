package com.smartpos.tenant.repository;

import com.smartpos.tenant.entity.TenantStatusHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TenantStatusHistoryRepository extends JpaRepository<TenantStatusHistoryEntity, UUID> {
}