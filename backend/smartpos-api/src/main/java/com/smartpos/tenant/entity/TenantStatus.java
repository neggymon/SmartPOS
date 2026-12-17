package com.smartpos.tenant.entity;

public enum TenantStatus {
    ACTIVE,
    INACTIVE,
    SUSPENDED;

    public boolean canTransitionTo(TenantStatus target) {
        return switch (this) {
            case ACTIVE -> target == INACTIVE || target == SUSPENDED;
            case INACTIVE, SUSPENDED -> target == ACTIVE;
        };
    }
}

