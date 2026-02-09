package com.agenticsystem.app.graphql;

import com.agenticsystem.app.graphql.input.PageInput;
import com.agenticsystem.app.graphql.input.PublishPqManifestInput;
import com.agenticsystem.app.graphql.input.SetProviderPolicyInput;
import com.agenticsystem.app.graphql.input.SubmitExecutionInput;
import com.agenticsystem.app.graphql.input.SwitchPqActiveSetInput;
import com.agenticsystem.app.model.BudgetStatusView;
import com.agenticsystem.app.model.ExecutionAttemptView;
import com.agenticsystem.app.model.ExecutionFilter;
import com.agenticsystem.app.model.ExecutionView;
import com.agenticsystem.app.model.ExecutionsPageView;
import com.agenticsystem.app.model.PqRegistryStatusView;
import com.agenticsystem.app.model.ProviderHealthView;
import com.agenticsystem.app.model.ProviderPolicyView;
import com.agenticsystem.app.model.ViewerContextView;
import com.agenticsystem.app.service.BudgetService;
import com.agenticsystem.app.service.ExecutionService;
import com.agenticsystem.app.service.PqRegistryService;
import com.agenticsystem.app.service.ProviderPolicyService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Controller;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Controller
public class ExecutionGraphqlController {
    private final ExecutionService executionService;
    private final PqRegistryService pqRegistryService;
    private final BudgetService budgetService;
    private final ProviderPolicyService providerPolicyService;

    public ExecutionGraphqlController(
            ExecutionService executionService,
            PqRegistryService pqRegistryService,
            BudgetService budgetService,
            ProviderPolicyService providerPolicyService
    ) {
        this.executionService = executionService;
        this.pqRegistryService = pqRegistryService;
        this.budgetService = budgetService;
        this.providerPolicyService = providerPolicyService;
    }

    @MutationMapping
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public ExecutionView submitExecution(@Argument SubmitExecutionInput input) {
        ExecutionView execution = executionService.submit(input);
        budgetService.reserve(input.orgId(), execution.id());
        return execution;
    }

    @MutationMapping
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public ExecutionView cancelExecution(@Argument UUID executionId) {
        ExecutionView canceled = executionService.cancel(executionId);
        budgetService.release(canceled.orgId(), canceled.id());
        return canceled;
    }

    @MutationMapping
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public ExecutionView applyLegalHold(@Argument UUID executionId, @Argument String reason) {
        return executionService.applyLegalHold(executionId, reason);
    }

    @MutationMapping
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public ExecutionView releaseLegalHold(@Argument UUID executionId) {
        return executionService.releaseLegalHold(executionId);
    }

    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PqRegistryStatusView publishPqManifest(@Argument PublishPqManifestInput input) {
        return pqRegistryService.publish(input, "graphql");
    }

    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PqRegistryStatusView switchPqActiveSet(@Argument SwitchPqActiveSetInput input) {
        return pqRegistryService.switchActive(input, "graphql");
    }

    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ProviderHealthView setProviderPolicy(@Argument SetProviderPolicyInput input) {
        return providerPolicyService.setPolicy(input);
    }

    @QueryMapping
    @PreAuthorize("hasAnyRole('VIEWER','OPERATOR','ADMIN')")
    public ViewerContextView viewerContext(Authentication authentication) {
        String userId = authentication.getName();
        String orgId = null;
        String locale = null;
        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            Object orgClaim = jwtAuth.getToken().getClaims().get("org_id");
            if (orgClaim != null) {
                orgId = String.valueOf(orgClaim);
            }
            Object localeClaim = jwtAuth.getToken().getClaims().get("locale");
            if (localeClaim != null) {
                locale = String.valueOf(localeClaim);
            }
        }

        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .sorted()
                .collect(Collectors.toList());
        return new ViewerContextView(userId, orgId, roles, locale);
    }

    @QueryMapping
    @PreAuthorize("hasAnyRole('VIEWER','OPERATOR','ADMIN')")
    public ExecutionView execution(@Argument UUID id) {
        return executionService.findById(id);
    }

    @QueryMapping
    @PreAuthorize("hasAnyRole('VIEWER','OPERATOR','ADMIN')")
    public ExecutionsPageView executions(@Argument ExecutionFilter filter, @Argument PageInput page) {
        return executionService.list(filter, page);
    }

    @QueryMapping
    @PreAuthorize("hasAnyRole('VIEWER','OPERATOR','ADMIN')")
    public List<ExecutionAttemptView> attempts(@Argument UUID executionId) {
        return executionService.attempts(executionId);
    }

    @QueryMapping
    @PreAuthorize("hasAnyRole('VIEWER','OPERATOR','ADMIN')")
    public PqRegistryStatusView pqRegistryStatus() {
        return pqRegistryService.status();
    }

    @QueryMapping
    @PreAuthorize("hasAnyRole('VIEWER','OPERATOR','ADMIN')")
    public BudgetStatusView budgetStatus(@Argument UUID orgId) {
        return budgetService.status(orgId);
    }

    @QueryMapping
    @PreAuthorize("hasAnyRole('VIEWER','OPERATOR','ADMIN')")
    public List<ProviderHealthView> providerHealth() {
        return providerPolicyService.listHealth();
    }

    @QueryMapping
    @PreAuthorize("hasAnyRole('VIEWER','OPERATOR','ADMIN')")
    public List<ProviderPolicyView> providerPolicies() {
        return providerPolicyService.listPolicies();
    }
}
