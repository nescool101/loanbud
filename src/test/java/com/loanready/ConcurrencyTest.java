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
        // different target statuses so every request is a real change
        var statuses = List.of("approved", "rejected", "received", "requested");
        for (int i = 0; i < n; i++) { var s = statuses.get(i % 4); tasks.add(() -> doPatch("app_003", "bank_statements", s, 0)); }
        var codes = runAll(tasks);
        assertEquals(1, codes.stream().filter(c -> c == 200).count(), codes.toString());
        assertEquals(n - 1, codes.stream().filter(c -> c == 409).count(), codes.toString());
        assertEquals(1L, docs.findByApplicationIdAndType("app_003", DocumentType.bank_statements).orElseThrow().version);
    }

    @Test void sameDocSameStatusSameVersionOneWinner() throws Exception {
        var tasks = new ArrayList<Callable<Integer>>();
        for (int i = 0; i < 20; i++) tasks.add(() -> doPatch("app_003", "bank_statements", "approved", 0));
        var codes = runAll(tasks);
        assertEquals(1, codes.stream().filter(c -> c == 200).count(), codes.toString());
    }

    @Test void differentDocsAllSucceed() throws Exception {
        var tasks = new ArrayList<Callable<Integer>>();
        for (var t : DocumentType.values()) tasks.add(() -> doPatch("app_003", t.name(), "approved", 0));
        tasks.add(() -> doPatch("app_001", "balance_sheet", "approved", 0));
        tasks.add(() -> doPatch("app_001", "business_license", "approved", 0));
        var codes = runAll(tasks);
        assertTrue(codes.stream().allMatch(c -> c == 200), codes.toString());
        for (var id : List.of("app_001", "app_003"))
            mvc.perform(get("/api/applications/" + id)).andExpect(jsonPath("$.readiness.approved").value(5))
                    .andExpect(jsonPath("$.readiness.ready").value(true));
    }
}
