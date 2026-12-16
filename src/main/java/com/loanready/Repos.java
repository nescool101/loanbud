package com.loanready;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

interface ApplicationRepo extends JpaRepository<LoanApplication, String> {}

interface DocumentRepo extends JpaRepository<DocumentRecord, Long> {
    List<DocumentRecord> findByApplicationId(String applicationId);
    Optional<DocumentRecord> findByApplicationIdAndType(String applicationId, DocumentType type);
}
