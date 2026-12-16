package com.loanready;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class TransitionTest extends IntegrationBase {
    @Test void allPairs() throws Exception {
        for (var from : DocumentStatus.values()) for (var to : DocumentStatus.values()) {
            var d = docs.findByApplicationIdAndType("app_003", DocumentType.bank_statements).orElseThrow();
            d.status = from; d = docs.saveAndFlush(d);
            var r = mvc.perform(patch("/api/applications/app_003/documents/bank_statements").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"status\":\"" + to + "\",\"version\":" + d.version + "}"));
            var tag = from + "->" + to;
            if (from == to) {
                r.andExpect(status().isOk()).andExpect(jsonPath("$.document.version").value(d.version));
            } else if (from.allowedNext().contains(to)) {
                r.andExpect(status().isOk()).andExpect(jsonPath("$.document.status").value(to.name()))
                        .andExpect(jsonPath("$.document.version").value(d.version + 1));
            } else {
                r.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.status").value(422))
                        .andExpect(jsonPath("$.allowedNext.length()").value(from.allowedNext().size()));
                assertEquals(from, docs.findByApplicationIdAndType("app_003", DocumentType.bank_statements).orElseThrow().status, tag);
            }
        }
    }

    @Test void legalTable() {
        assertEquals(java.util.List.of(DocumentStatus.requested), DocumentStatus.missing.allowedNext());
        assertEquals(java.util.List.of(DocumentStatus.requested), DocumentStatus.rejected.allowedNext());
        assertEquals(java.util.List.of(DocumentStatus.rejected), DocumentStatus.approved.allowedNext());
    }

    @Test void conflictBeatsIllegal() throws Exception {
        mvc.perform(patch("/api/applications/app_003/documents/bank_statements").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"approved\",\"version\":99}")).andExpect(status().isConflict());
    }

    @Test void getShowsAllowedNext() throws Exception {
        mvc.perform(get("/api/applications/app_001")).andExpect(jsonPath("$.documents[3].allowedNext[0]").value("approved"))
                .andExpect(jsonPath("$.documents[3].allowedNext[1]").value("rejected"));
    }
}
