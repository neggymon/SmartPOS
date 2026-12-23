package com.smartpos;

import com.smartpos.support.PostgresTestConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("integration")
@Import(PostgresTestConfiguration.class)
class PostgresSchemaIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from tenant_status_history");
        jdbc.update("delete from tenants");
    }

    @Test
    void allMigrationsApplyAndHibernateValidates() {
        Integer failed = jdbc.queryForObject(
                "select count(*) from flyway_schema_history where success = false", Integer.class);
        Integer applied = jdbc.queryForObject(
                "select count(*) from flyway_schema_history where version is not null and success = true",
                Integer.class);

        assertEquals(0, failed);
        assertTrue(applied >= 5, "expected at least V1 to V5, found " + applied);
    }

    @Test
    void rejectsEmailThatIsNotNormalized() {
        DataIntegrityViolationException ex = assertThrows(DataIntegrityViolationException.class,
                () -> insertTenant("mixed-email", "Owner@Test.COM"));
        assertTrue(ex.getMessage().contains("chk_tenants_email_normalized"));
    }

    @Test
    void rejectsSlugThatIsNotNormalized() {
        DataIntegrityViolationException ex = assertThrows(DataIntegrityViolationException.class,
                () -> insertTenant("Mixed-Slug", "slug@test.com"));
        assertTrue(ex.getMessage().contains("chk_tenants_slug_normalized"));
    }

    @Test
    void rejectsDuplicateEmail() {
        insertTenant("first-one", "same@test.com");

        DataIntegrityViolationException ex = assertThrows(DataIntegrityViolationException.class,
                () -> insertTenant("second-one", "same@test.com"));
        assertTrue(ex.getMessage().contains("uk_tenants_email"));
    }

    @Test
    void rejectsUnknownTenantStatus() {
        DataIntegrityViolationException ex = assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("insert into tenants (id, name, slug, email, status) "
                        + "values (?, 'T', 'bad-status', 'bad@test.com', 'DELETED')", UUID.randomUUID()));
        assertTrue(ex.getMessage().contains("chk_tenants_status"));
    }

    @Test
    void rejectsStatusHistoryThatChangesNothing() {
        UUID tenantId = insertTenant("no-change", "nochange@test.com");

        DataIntegrityViolationException ex = assertThrows(DataIntegrityViolationException.class,
                () -> insertHistory(tenantId, "ACTIVE", "ACTIVE"));
        assertTrue(ex.getMessage().contains("chk_tenant_status_history_changed"));
    }

    @Test
    void tenantWithHistoryCannotBeDeleted() {
        UUID tenantId = insertTenant("has-history", "history@test.com");
        insertHistory(tenantId, "ACTIVE", "SUSPENDED");

        DataIntegrityViolationException ex = assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("delete from tenants where id = ?", tenantId));
        assertTrue(ex.getMessage().contains("fk_tenant_status_history_tenant"));
    }

    private UUID insertTenant(String slug, String email) {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into tenants (id, name, slug, email) values (?, 'T', ?, ?)", id, slug, email);
        return id;
    }

    private void insertHistory(UUID tenantId, String from, String to) {
        jdbc.update("insert into tenant_status_history "
                        + "(id, tenant_id, from_status, to_status, reason, changed_by) values (?, ?, ?, ?, 'x', 'x')",
                UUID.randomUUID(), tenantId, from, to);
    }
}