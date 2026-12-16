package com.loanready;

import static com.loanready.DocumentStatus.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class ReadinessServiceTest {
    final ReadinessService svc = new ReadinessService();

    List<DocumentRecord> docs(DocumentStatus... s) {
        var t = DocumentType.values();
        var l = new ArrayList<DocumentRecord>();
        for (int i = 0; i < s.length; i++) l.add(new DocumentRecord("x", t[i], s[i]));
        return l;
    }

    @Test void threeOfFive() {
        var r = svc.compute(docs(approved, approved, approved, received, requested));
        assertEquals(3, r.approved()); assertEquals(5, r.required()); assertFalse(r.ready());
    }
    @Test void fiveOfFive() { assertTrue(svc.compute(docs(approved, approved, approved, approved, approved)).ready()); }
    @Test void zeroOfFive() {
        var r = svc.compute(docs(received, missing, requested, rejected, missing));
        assertEquals(0, r.approved()); assertFalse(r.ready());
    }
    @Test void missingRowIsNotReady() {
        var r = svc.compute(docs(approved, approved, approved, approved));
        assertEquals(4, r.approved()); assertFalse(r.ready());
        assertFalse(svc.compute(List.of()).ready());
    }
    @Test void rejectedIsNotApproved() {
        assertFalse(svc.compute(docs(approved, approved, approved, approved, rejected)).ready());
    }
    @Test void duplicateTypeCountedOnce() {
        var l = docs(approved); l.add(new DocumentRecord("x", DocumentType.business_tax_return, approved));
        assertEquals(1, svc.compute(l).approved());
    }
}
