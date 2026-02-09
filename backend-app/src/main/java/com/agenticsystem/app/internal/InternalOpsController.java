package com.agenticsystem.app.internal;

import com.agenticsystem.app.config.BackendProperties;
import com.agenticsystem.app.internal.input.BudgetReconcileRequest;
import com.agenticsystem.app.internal.input.DlqRedriveRequest;
import com.agenticsystem.app.internal.input.DriftEventResponse;
import com.agenticsystem.app.service.BudgetReconciliationJob;
import com.agenticsystem.app.service.BudgetService;
import com.agenticsystem.app.service.DlqService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/internal/v1")
@Validated
public class InternalOpsController {
    private final DlqService dlqService;
    private final BudgetService budgetService;
    private final BudgetReconciliationJob reconciliationJob;
    private final BackendProperties properties;

    public InternalOpsController(
            DlqService dlqService,
            BudgetService budgetService,
            BudgetReconciliationJob reconciliationJob,
            BackendProperties properties
    ) {
        this.dlqService = dlqService;
        this.budgetService = budgetService;
        this.reconciliationJob = reconciliationJob;
        this.properties = properties;
    }

    @PostMapping("/dlq/redrive")
    public ResponseEntity<DriftEventResponse> redriveDlq(@Valid @RequestBody DlqRedriveRequest request, Authentication authentication) {
        requireOps(authentication);
        if (request.maxBatch() > properties.getOps().getMaxDlqRedriveBatch()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "maxBatch above configured cap");
        }
        if (!dlqService.canRedrive(request.dedupKey())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "duplicate redrive request");
        }
        int redriven = dlqService.redrive(request.maxBatch());
        return ResponseEntity.accepted().body(new DriftEventResponse("redrive-accepted:" + redriven));
    }

    @PostMapping("/budget/reconcile")
    public ResponseEntity<DriftEventResponse> reconcileBudget(@Valid @RequestBody BudgetReconcileRequest request, Authentication authentication) {
        requireOps(authentication);
        if (request.rebuildFromDataLoss()) {
            budgetService.rebuildFromLedger();
        }
        reconciliationJob.reconcileNow();
        return ResponseEntity.accepted().body(new DriftEventResponse("reconcile-triggered"));
    }

    private static void requireOps(Authentication authentication) {
        if (!(authentication instanceof JwtAuthenticationToken jwtAuth)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "ops authorization required");
        }
        Object scopeClaim = jwtAuth.getToken().getClaims().get("scope");
        if (scopeClaim instanceof String scopeValue) {
            if (!scopeValue.contains("ops")) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "ops scope missing");
            }
            return;
        }
        if (scopeClaim instanceof List<?> scopes) {
            boolean hasOps = scopes.stream().anyMatch(item -> "ops".equalsIgnoreCase(String.valueOf(item)));
            if (hasOps) {
                return;
            }
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "ops scope missing");
    }
}
