package com.loanready;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SeedTest extends IntegrationBase {
    @Test void idempotentAndPreservesChanges() {
        assertEquals(3, apps.count()); assertEquals(15, docs.count());
        var d = docs.findByApplicationIdAndType("app_003", DocumentType.bank_statements).orElseThrow();
        d.status = DocumentStatus.approved; docs.saveAndFlush(d);
        seed.seed(); seed.seed();
        assertEquals(3, apps.count()); assertEquals(15, docs.count());
        assertEquals(DocumentStatus.approved, docs.findByApplicationIdAndType("app_003", DocumentType.bank_statements).orElseThrow().status);
    }
}
