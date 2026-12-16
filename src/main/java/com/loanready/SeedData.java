package com.loanready;

import static com.loanready.DocumentStatus.*;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Seeds demo data only when the DB has no applications. */
@Component
public class SeedData implements ApplicationRunner {
    private final ApplicationRepo apps;
    private final DocumentRepo docs;

    SeedData(ApplicationRepo apps, DocumentRepo docs) { this.apps = apps; this.docs = docs; }

    @Override public void run(ApplicationArguments args) { seed(); }

    @Transactional
    public void seed() {
        if (apps.count() > 0) return;
        add("app_001", "Acme Construction LLC", "John Smith", 250000, approved, approved, approved, received, requested);
        add("app_002", "Bluebird Logistics Inc", "Sarah Johnson", 120000, approved, approved, approved, approved, approved);
        add("app_003", "Greenfield Foods LLC", "Michael Brown", 400000, received, missing, requested, rejected, missing);
    }

    private void add(String id, String biz, String who, long amt, DocumentStatus... s) {
        apps.save(new LoanApplication(id, biz, who, amt));
        var types = DocumentType.values();
        for (int i = 0; i < types.length; i++) docs.save(new DocumentRecord(id, types[i], s[i]));
    }
}
