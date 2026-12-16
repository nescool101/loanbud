package com.loanready;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class ConcurrencyTest extends IntegrationBase {
    int doPatch(String app, String type, String status, int version) throws Exception {
        return mvc.perform(patch("/api/applications/{a}/documents/{t}", app, type).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + status + "\",\"version\":" + version + "}")).andReturn().getResponse().getStatus();
    }

    <T> List<T> runAll(List<Callable<T>> tasks) throws Exception {
        try (var ex = Executors.newVirtualThreadPerTaskExecutor()) {
            var start = new CountDownLatch(1);
            var fs = tasks.stream().map(t -> ex.submit(() -> { start.await(); return t.call(); })).toList();
            start.countDown();
            var out = new ArrayList<T>();
            for (var f : fs) out.add(f.get(30, TimeUnit.SECONDS));
            return out;
        }
    }

    @Test void sameDocSameVersionOneWinner() throws Exception {
        int n = 20;
        var tasks = new ArrayList<Callable<Integer>>();
        // received -> approved|rejected, both legal, so a loser is always 409 (never 422)
        var statuses = List.of("approved", "rejected");
        for (int i = 0; i < n; i++) { var s = statuses.get(i % 2); tasks.add(() -> doPatch("app_001", "balance_sheet", s, 0)); }
        var codes = runAll(tasks);
        assertEquals(1, codes.stream().filter(c -> c == 200).count(), codes.toString());
        assertEquals(n - 1, codes.stream().filter(c -> c == 409).count(), codes.toString());
        assertEquals(1L, docs.findByApplicationIdAndType("app_001", DocumentType.balance_sheet).orElseThrow().version);
    }

    @Test void sameDocSameStatusSameVersionOneWinner() throws Exception {
        var tasks = new ArrayList<Callable<Integer>>();
        for (int i = 0; i < 20; i++) tasks.add(() -> doPatch("app_001", "balance_sheet", "approved", 0));
        var codes = runAll(tasks);
        assertEquals(1, codes.stream().filter(c -> c == 200).count(), codes.toString());
    }

    @Test void differentDocsAllSucceed() throws Exception {
        var tasks = new ArrayList<Callable<Integer>>();
        for (var t : DocumentType.values()) tasks.add(() -> doPatch("app_002", t.name(), "rejected", 0));
        tasks.add(() -> doPatch("app_001", "balance_sheet", "approved", 0));
        tasks.add(() -> doPatch("app_001", "business_license", "received", 0));
        var codes = runAll(tasks);
        assertTrue(codes.stream().allMatch(c -> c == 200), codes.toString());
        mvc.perform(get("/api/applications/app_002")).andExpect(jsonPath("$.readiness.approved").value(0))
                .andExpect(jsonPath("$.readiness.ready").value(false));
        mvc.perform(get("/api/applications/app_001")).andExpect(jsonPath("$.readiness.approved").value(4))
                .andExpect(jsonPath("$.readiness.ready").value(false));
    }
}
