package com.loanready;

import java.util.List;

public enum DocumentStatus {
    missing, requested, received, approved, rejected;

    /** Legal next statuses (same-status is a separate idempotent no-op). */
    public List<DocumentStatus> allowedNext() {
        return switch (this) {
            case missing -> List.of(requested);
            case requested -> List.of(received);
            case received -> List.of(approved, rejected);
            case rejected -> List.of(requested);
            case approved -> List.of(rejected);
        };
    }
}
