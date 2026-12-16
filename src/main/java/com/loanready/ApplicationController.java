package com.loanready;

import com.loanready.LoanService.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {
    public record PatchRequest(@NotNull DocumentStatus status, @NotNull Long version) {}

    private final LoanService svc;
    ApplicationController(LoanService svc) { this.svc = svc; }

    @GetMapping List<Summary> list() { return svc.list(); }

    @GetMapping("/{id}") Detail get(@PathVariable String id) { return svc.get(id); }

    @PatchMapping("/{id}/documents/{type}")
    Updated patch(@PathVariable String id, @PathVariable String type, @Valid @RequestBody PatchRequest r) {
        return svc.update(id, type, r.status(), r.version());
    }
}
