package com.agenticsystem.app.graphql;

import com.agenticsystem.app.graphql.input.ApproveTaskInput;
import com.agenticsystem.app.graphql.input.AssignTaskInput;
import com.agenticsystem.app.graphql.input.CreateAgentInput;
import com.agenticsystem.app.graphql.input.CreateTaskInput;
import com.agenticsystem.app.graphql.input.CreateTeamInput;
import com.agenticsystem.app.graphql.input.PageInput;
import com.agenticsystem.app.graphql.input.RunTaskInput;
import com.agenticsystem.app.graphql.input.SetTeamRoleBindingInput;
import com.agenticsystem.app.graphql.input.TaskFilterInput;
import com.agenticsystem.app.graphql.input.UpdateAgentInput;
import com.agenticsystem.app.graphql.input.UpdateTeamInput;
import com.agenticsystem.app.model.AgentView;
import com.agenticsystem.app.model.ExecutionEventView;
import com.agenticsystem.app.model.ExecutionPlanView;
import com.agenticsystem.app.model.TaskEventView;
import com.agenticsystem.app.model.TaskView;
import com.agenticsystem.app.model.TeamRoleBindingView;
import com.agenticsystem.app.model.TeamView;
import com.agenticsystem.app.service.TaskEventStreamService;
import com.agenticsystem.app.service.TaskOrchestrationService;
import com.agenticsystem.app.service.TeamAgentService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SubscriptionMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.UUID;

@Controller
public class TeamTaskGraphqlController {
    private final TeamAgentService teamAgentService;
    private final TaskOrchestrationService taskOrchestrationService;
    private final TaskEventStreamService taskEventStreamService;

    public TeamTaskGraphqlController(
            TeamAgentService teamAgentService,
            TaskOrchestrationService taskOrchestrationService,
            TaskEventStreamService taskEventStreamService
    ) {
        this.teamAgentService = teamAgentService;
        this.taskOrchestrationService = taskOrchestrationService;
        this.taskEventStreamService = taskEventStreamService;
    }

    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    public TeamView createTeam(@Argument CreateTeamInput input, Authentication authentication) {
        return teamAgentService.createTeam(input, authentication.getName());
    }

    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    public TeamView updateTeam(@Argument UpdateTeamInput input, Authentication authentication) {
        return teamAgentService.updateTeam(input, authentication.getName());
    }

    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    public TeamRoleBindingView setTeamRoleBinding(@Argument SetTeamRoleBindingInput input, Authentication authentication) {
        return teamAgentService.setRoleBinding(input, authentication.getName());
    }

    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    public AgentView createAgent(@Argument CreateAgentInput input, Authentication authentication) {
        return teamAgentService.createAgent(input, authentication.getName());
    }

    @MutationMapping
    @PreAuthorize("hasRole('ADMIN')")
    public AgentView updateAgent(@Argument UpdateAgentInput input, Authentication authentication) {
        return teamAgentService.updateAgent(input, authentication.getName());
    }

    @MutationMapping
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public TaskView createTask(@Argument CreateTaskInput input, Authentication authentication) {
        return taskOrchestrationService.createTask(input, authentication.getName());
    }

    @MutationMapping
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public TaskView assignTask(@Argument AssignTaskInput input, Authentication authentication) {
        return taskOrchestrationService.assignTask(input, authentication.getName());
    }

    @MutationMapping
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public TaskView runTask(@Argument RunTaskInput input, Authentication authentication) {
        return taskOrchestrationService.runTask(input.taskId(), authentication.getName());
    }

    @MutationMapping
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public TaskView approveTask(@Argument ApproveTaskInput input, Authentication authentication) {
        return taskOrchestrationService.approveTask(input, authentication.getName());
    }

    @QueryMapping
    @PreAuthorize("hasAnyRole('VIEWER','OPERATOR','ADMIN')")
    public List<TeamView> teams(@Argument UUID orgId, @Argument UUID projectId) {
        return teamAgentService.teams(orgId, projectId);
    }

    @QueryMapping
    @PreAuthorize("hasAnyRole('VIEWER','OPERATOR','ADMIN')")
    public List<AgentView> agents(@Argument UUID orgId, @Argument UUID teamId) {
        return teamAgentService.agents(orgId, teamId);
    }

    @QueryMapping
    @PreAuthorize("hasAnyRole('VIEWER','OPERATOR','ADMIN')")
    public List<TaskView> tasks(@Argument TaskFilterInput filter, @Argument PageInput page) {
        return taskOrchestrationService.tasks(filter);
    }

    @QueryMapping
    @PreAuthorize("hasAnyRole('VIEWER','OPERATOR','ADMIN')")
    public TaskView task(@Argument UUID id) {
        return taskOrchestrationService.task(id);
    }

    @QueryMapping
    @PreAuthorize("hasAnyRole('VIEWER','OPERATOR','ADMIN')")
    public ExecutionPlanView executionPlan(@Argument UUID taskId) {
        return taskOrchestrationService.executionPlan(taskId);
    }

    @SubscriptionMapping
    @PreAuthorize("hasAnyRole('VIEWER','OPERATOR','ADMIN')")
    public Flux<TaskEventView> taskEvents(@Argument UUID taskId) {
        return taskEventStreamService.taskEvents(taskId);
    }

    @SubscriptionMapping
    @PreAuthorize("hasAnyRole('VIEWER','OPERATOR','ADMIN')")
    public Flux<ExecutionEventView> executionEvents(@Argument UUID executionId) {
        return taskEventStreamService.executionEvents(executionId);
    }
}
