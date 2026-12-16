package com.loanready;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class LoanApplication {
    @Id String id;
    String businessName;
    String applicant;
    BigDecimal loanAmount;
    String status = "collecting_documents";
    @Version Long version;

    protected LoanApplication() {}
    LoanApplication(String id, String businessName, String applicant, long amount) {
        this.id = id; this.businessName = businessName; this.applicant = applicant; this.loanAmount = BigDecimal.valueOf(amount);
    }
}
