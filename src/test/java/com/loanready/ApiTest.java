package com.loanready;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class ApiTest extends IntegrationBase {
    ResultActions doPatch(String app, String type, String body) throws Exception {
        return mvc.perform(patch("/api/applications/{a}/documents/{t}", app, type)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test void list() throws Exception {
        mvc.perform(get("/api/applications")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].id").value("app_001"))
                .andExpect(jsonPath("$[0].readiness.approved").value(3))
                .andExpect(jsonPath("$[0].readiness.ready").value(false))
                .andExpect(jsonPath("$[1].readiness.approved").value(5))
                .andExpect(jsonPath("$[1].readiness.ready").value(true))
                .andExpect(jsonPath("$[2].readiness.approved").value(0))
                .andExpect(jsonPath("$[2].readiness.ready").value(false));
    }

    @Test void detail() throws Exception {
        mvc.perform(get("/api/applications/app_001")).andExpect(status().isOk())
                .andExpect(jsonPath("$.application.businessName").value("Acme Construction LLC"))
                .andExpect(jsonPath("$.documents.length()").value(5))
                .andExpect(jsonPath("$.readiness.approved").value(3));
    }

    @Test void detail404() throws Exception {
        mvc.perform(get("/api/applications/nope")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test void patchChangesReadiness() throws Exception {
        doPatch("app_001", "balance_sheet", "{\"status\":\"approved\",\"version\":0}").andExpect(status().isOk())
                .andExpect(jsonPath("$.document.version").value(1))
                .andExpect(jsonPath("$.readiness.approved").value(4))
                .andExpect(jsonPath("$.readiness.ready").value(false));
        doPatch("app_001", "business_license", "{\"status\":\"received\",\"version\":0}").andExpect(status().isOk());
        doPatch("app_001", "business_license", "{\"status\":\"approved\",\"version\":1}").andExpect(status().isOk())
                .andExpect(jsonPath("$.readiness.ready").value(true));
        // approved -> rejected drops readiness
        doPatch("app_002", "bank_statements", "{\"status\":\"rejected\",\"version\":0}").andExpect(status().isOk())
                .andExpect(jsonPath("$.readiness.approved").value(4))
                .andExpect(jsonPath("$.readiness.ready").value(false));
    }

    @Test void sameStatusIdempotent() throws Exception {
        doPatch("app_001", "business_tax_return", "{\"status\":\"approved\",\"version\":0}").andExpect(status().isOk())
                .andExpect(jsonPath("$.document.version").value(0));
        doPatch("app_001", "business_tax_return", "{\"status\":\"approved\",\"version\":0}").andExpect(status().isOk())
                .andExpect(jsonPath("$.document.version").value(0));
    }

    @Test void staleVersion409() throws Exception {
        doPatch("app_001", "balance_sheet", "{\"status\":\"approved\",\"version\":0}").andExpect(status().isOk());
        doPatch("app_001", "balance_sheet", "{\"status\":\"rejected\",\"version\":0}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
        // stale version also conflicts when status unchanged
        doPatch("app_001", "balance_sheet", "{\"status\":\"approved\",\"version\":0}").andExpect(status().isConflict());
    }

    @Test void notFound404() throws Exception {
        doPatch("nope", "balance_sheet", "{\"status\":\"approved\",\"version\":0}").andExpect(status().isNotFound());
        doPatch("app_001", "passport", "{\"status\":\"approved\",\"version\":0}").andExpect(status().isNotFound());
        // valid type but no row
        docs.delete(docs.findByApplicationIdAndType("app_001", DocumentType.balance_sheet).orElseThrow());
        doPatch("app_001", "balance_sheet", "{\"status\":\"approved\",\"version\":0}").andExpect(status().isNotFound());
    }

    @Test void badRequest400() throws Exception {
        doPatch("app_001", "balance_sheet", "{\"status\":\"bogus\",\"version\":0}").andExpect(status().isBadRequest());
        doPatch("app_001", "balance_sheet", "{\"version\":0}").andExpect(status().isBadRequest());
        doPatch("app_001", "balance_sheet", "{\"status\":\"approved\"}").andExpect(status().isBadRequest());
        doPatch("app_001", "balance_sheet", "not json").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test void swagger() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }
}
