package com.loanready;

import java.util.Collection;
import java.util.EnumSet;
import org.springframework.stereotype.Service;

/** Readiness is always derived from document rows, never stored. */
@Service
public class ReadinessService {
    public record Readiness(int approved, int required, boolean ready) {}

    public Readiness compute(Collection<DocumentRecord> docs) {
        var approved = EnumSet.noneOf(DocumentType.class);
        for (var d : docs) if (d.status == DocumentStatus.approved) approved.add(d.type);
        int req = DocumentType.values().length;
        return new Readiness(approved.size(), req, approved.size() == req);
    }
}
