package com.loanready;

import com.loanready.ReadinessService.Readiness;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class LoanService {
    public record Summary(String id, String businessName, String applicant, BigDecimal loanAmount, String status, Readiness readiness) {}
    public record DocView(DocumentType type, DocumentStatus status, List<DocumentStatus> allowedNext, Long version, Instant updatedAt) {}
    public record Detail(Summary application, List<DocView> documents, Readiness readiness) {}
    public record Updated(DocView document, Readiness readiness) {}

    private final ApplicationRepo apps;
    private final DocumentRepo docs;
    private final ReadinessService readiness;

    LoanService(ApplicationRepo apps, DocumentRepo docs, ReadinessService readiness) {
        this.apps = apps; this.docs = docs; this.readiness = readiness;
    }

    @Transactional(readOnly = true)
    public List<Summary> list() {
        var byApp = docs.findAll().stream().collect(Collectors.groupingBy(d -> d.applicationId));
        return apps.findAll().stream().sorted(Comparator.comparing(a -> a.id))
                .map(a -> summary(a, byApp.getOrDefault(a.id, List.of()))).toList();
    }

    @Transactional(readOnly = true)
    public Detail get(String id) {
        var a = app(id);
        var d = docs.findByApplicationId(id);
        var sorted = d.stream().sorted(Comparator.comparing(x -> x.type)).map(LoanService::view).toList();
        return new Detail(summary(a, d), sorted, readiness.compute(d));
    }

    public Updated update(String id, String type, DocumentStatus status, long version) {
        app(id);
        DocumentType t;
        try { t = DocumentType.valueOf(type); }
        catch (IllegalArgumentException e) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown document type: " + type); }
        var doc = docs.findByApplicationIdAndType(id, t)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No document " + type + " for " + id));
        if (doc.version != version)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Version conflict: current is " + doc.version);
        if (doc.status != status) { // same status = idempotent no-op, no version bump
            if (!doc.status.allowedNext().contains(status)) {
                var pd = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(422),
                        "Illegal transition " + doc.status + " -> " + status + ". Allowed: " + doc.status.allowedNext());
                pd.setProperty("allowedNext", doc.status.allowedNext());
                throw new ErrorResponseException(HttpStatusCode.valueOf(422), pd, null);
            }
            doc.status = status;
            doc.updatedAt = Instant.now();
            docs.saveAndFlush(doc); // flush -> optimistic lock check inside the tx
        }
        return new Updated(view(doc), readiness.compute(docs.findByApplicationId(id)));
    }

    private LoanApplication app(String id) {
        return apps.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown application: " + id));
    }

    private Summary summary(LoanApplication a, List<DocumentRecord> d) {
        return new Summary(a.id, a.businessName, a.applicant, a.loanAmount, a.status, readiness.compute(d));
    }

    private static DocView view(DocumentRecord d) { return new DocView(d.type, d.status, d.status.allowedNext(), d.version, d.updatedAt); }
}
