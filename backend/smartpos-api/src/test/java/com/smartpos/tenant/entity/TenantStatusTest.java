package com.smartpos.tenant.entity;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TenantStatusTest {

    @ParameterizedTest(name = "{0} -> {1} allowed={2}")
    @CsvSource({
            "ACTIVE, ACTIVE, false",
            "ACTIVE, INACTIVE, true",
            "ACTIVE, SUSPENDED, true",
            "INACTIVE, ACTIVE, true",
            "INACTIVE, INACTIVE, false",
            "INACTIVE, SUSPENDED, false",
            "SUSPENDED, ACTIVE, true",
            "SUSPENDED, INACTIVE, false",
            "SUSPENDED, SUSPENDED, false"
    })
    void transitionRules(TenantStatus from, TenantStatus to, boolean allowed) {
        assertEquals(allowed, from.canTransitionTo(to));
    }
}