package com.smartpos;

import com.smartpos.common.exception.DuplicateResourceException;
import com.smartpos.common.exception.InvalidStatusTransitionException;
import com.smartpos.support.PostgresTestConfiguration;
import com.smartpos.tenant.dto.request.ChangeTenantStatusRequest;
import com.smartpos.tenant.dto.request.CreateTenantRequest;
import com.smartpos.tenant.dto.response.TenantResponse;
import com.smartpos.tenant.entity.TenantStatus;
import com.smartpos.tenant.service.TenantService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("integration")
@Import(PostgresTestConfiguration.class)
class TenantConcurrencyIntegrationTest {

    @Autowired
    private TenantService tenantService;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from tenant_status_history");
        jdbc.update("delete from tenants");
    }

    @RepeatedTest(10)
    void sameSlugRaceCreatesExactlyOneTenant() throws Exception {
        CreateTenantRequest a = new CreateTenantRequest("Race A", "race-clinic", "race-a@test.com", null);
        CreateTenantRequest b = new CreateTenantRequest("Race B", "race-clinic", "race-b@test.com", null);

        List<Object> results = runTogether(() -> tenantService.create(a), () -> tenantService.create(b));

        assertEquals(1, successes(results));
        assertInstanceOf(DuplicateResourceException.class, theFailure(results));
        assertEquals(1, count("select count(*) from tenants where slug = 'race-clinic'"));
    }

    @RepeatedTest(10)
    void sameEmailRaceCreatesExactlyOneTenant() throws Exception {
        CreateTenantRequest a = new CreateTenantRequest("Race A", "race-slug-a", "race@test.com", null);
        CreateTenantRequest b = new CreateTenantRequest("Race B", "race-slug-b", "race@test.com", null);

        List<Object> results = runTogether(() -> tenantService.create(a), () -> tenantService.create(b));

        assertEquals(1, successes(results));
        assertInstanceOf(DuplicateResourceException.class, theFailure(results));
        assertEquals(1, count("select count(*) from tenants where email = 'race@test.com'"));
    }

    @RepeatedTest(10)
    void conflictingStatusChangesLetExactlyOneWin() throws Exception {
        UUID id = tenantService.create(
                new CreateTenantRequest("Status Race", "status-race", "status-race@test.com", null)).id();

        List<Object> results = runTogether(
                () -> tenantService.changeStatus(id,
                        new ChangeTenantStatusRequest(TenantStatus.INACTIVE, "closing"), "staff-one"),
                () -> tenantService.changeStatus(id,
                        new ChangeTenantStatusRequest(TenantStatus.SUSPENDED, "unpaid"), "staff-two"));

        assertEquals(1, successes(results));
        Object failure = theFailure(results);
        assertTrue(failure instanceof InvalidStatusTransitionException
                        || failure instanceof OptimisticLockingFailureException,
                "unexpected failure: " + failure);
        assertEquals(1, count("select count(*) from tenant_status_history where tenant_id = '" + id + "'"));
    }

    private List<Object> runTogether(Callable<?>... tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.length);
        CountDownLatch ready = new CountDownLatch(tasks.length);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Object>> futures = new ArrayList<>();
        for (Callable<?> task : tasks) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                try {
                    return task.call();
                } catch (Exception e) {
                    return e;
                }
            }));
        }
        ready.await();
        start.countDown();
        List<Object> results = new ArrayList<>();
        for (Future<Object> future : futures) {
            results.add(future.get(30, TimeUnit.SECONDS));
        }
        pool.shutdown();
        return results;
    }

    private static long successes(List<Object> results) {
        return results.stream().filter(r -> !(r instanceof Exception)).count();
    }

    private static Object theFailure(List<Object> results) {
        return results.stream().filter(r -> r instanceof Exception).findFirst().orElseThrow();
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }
}