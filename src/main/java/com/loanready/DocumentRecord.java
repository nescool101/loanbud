package com.loanready;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"applicationId", "type"}))
public class DocumentRecord {
    @Id @GeneratedValue Long id;
    @Column(nullable = false) String applicationId;
    @Enumerated(EnumType.STRING) @Column(nullable = false) DocumentType type;
    @Enumerated(EnumType.STRING) @Column(nullable = false) DocumentStatus status;
    @Version Long version;
    Instant updatedAt = Instant.now();

    protected DocumentRecord() {}
    DocumentRecord(String applicationId, DocumentType type, DocumentStatus status) {
        this.applicationId = applicationId; this.type = type; this.status = status;
    }
}
