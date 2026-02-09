package com.agenticsystem.app.service;

import com.agenticsystem.adapters.agent.AgentRecord;
import com.agenticsystem.adapters.agent.AgentStore;
import com.agenticsystem.adapters.team.TeamRecord;
import com.agenticsystem.adapters.team.TeamRoleBindingRecord;
import com.agenticsystem.adapters.team.TeamStore;
import com.agenticsystem.app.graphql.input.CreateAgentInput;
import com.agenticsystem.app.graphql.input.CreateTeamInput;
import com.agenticsystem.app.graphql.input.SetTeamRoleBindingInput;
import com.agenticsystem.app.graphql.input.UpdateAgentInput;
import com.agenticsystem.app.graphql.input.UpdateTeamInput;
import com.agenticsystem.app.model.AgentView;
import com.agenticsystem.app.model.TeamRoleBindingView;
import com.agenticsystem.app.model.TeamView;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TeamAgentService {
    private final ObjectProvider<TeamStore> teamStoreProvider;
    private final ObjectProvider<AgentStore> agentStoreProvider;

    private final Map<UUID, TeamView> teams = new ConcurrentHashMap<>();
    private final Map<UUID, AgentView> agents = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, TeamRoleBindingView>> roleBindings = new ConcurrentHashMap<>();

    public TeamAgentService(
            ObjectProvider<TeamStore> teamStoreProvider,
            ObjectProvider<AgentStore> agentStoreProvider
    ) {
        this.teamStoreProvider = teamStoreProvider;
        this.agentStoreProvider = agentStoreProvider;
    }

    public TeamView createTeam(CreateTeamInput input, String actor) {
        TeamStore store = teamStoreProvider.getIfAvailable();
        if (store != null) {
            TeamRecord record = store.create(
                    input.orgId(),
                    input.projectId(),
                    input.name(),
                    input.defaultMode(),
                    input.riskLevel(),
                    actor
            );
            return toView(record);
        }

        Instant now = Instant.now();
        TeamView view = new TeamView(
                UUID.randomUUID(),
                input.orgId(),
                input.projectId(),
                input.name(),
                input.defaultMode(),
                input.riskLevel(),
                now,
                now
        );
        teams.put(view.id(), view);
        return view;
    }

    public TeamView updateTeam(UpdateTeamInput input, String actor) {
        TeamStore store = teamStoreProvider.getIfAvailable();
        if (store != null) {
            return toView(store.update(input.teamId(), input.name(), input.defaultMode(), input.riskLevel(), actor));
        }

        TeamView current = teams.get(input.teamId());
        if (current == null) {
            throw new IllegalArgumentException("Team not found: " + input.teamId());
        }
        TeamView next = new TeamView(
                current.id(),
                current.orgId(),
                current.projectId(),
                input.name() == null || input.name().isBlank() ? current.name() : input.name(),
                input.defaultMode() == null ? current.defaultMode() : input.defaultMode(),
                input.riskLevel() == null ? current.riskLevel() : input.riskLevel(),
                current.createdAt(),
                Instant.now()
        );
        teams.put(next.id(), next);
        return next;
    }

    public TeamRoleBindingView setRoleBinding(SetTeamRoleBindingInput input, String actor) {
        TeamView team = requireTeam(input.teamId());
        TeamStore store = teamStoreProvider.getIfAvailable();
        if (store != null) {
            TeamRoleBindingRecord record = store.upsertRoleBinding(
                    team.orgId(),
                    input.teamId(),
                    input.role(),
                    input.primaryAgentId(),
                    input.secondaryAgentId(),
                    actor
            );
            return toView(record);
        }

        TeamRoleBindingView binding = new TeamRoleBindingView(
                UUID.randomUUID(),
                input.teamId(),
                input.role(),
                input.primaryAgentId(),
                input.secondaryAgentId(),
                Instant.now()
        );
        roleBindings.computeIfAbsent(input.teamId(), key -> new ConcurrentHashMap<>())
                .put(input.role().name(), binding);
        return binding;
    }

    public AgentView createAgent(CreateAgentInput input, String actor) {
        requireTeam(input.teamId());
        AgentStore store = agentStoreProvider.getIfAvailable();
        if (store != null) {
            AgentRecord record = store.create(
                    input.orgId(),
                    input.teamId(),
                    input.name(),
                    input.agentType(),
                    input.modelProfile(),
                    input.toolAllowlist(),
                    input.active() == null || input.active(),
                    actor
            );
            return toView(record);
        }

        Instant now = Instant.now();
        AgentView view = new AgentView(
                UUID.randomUUID(),
                input.orgId(),
                input.teamId(),
                input.name(),
                input.agentType(),
                input.modelProfile(),
                input.toolAllowlist() == null ? List.of() : List.copyOf(input.toolAllowlist()),
                input.active() == null || input.active(),
                now,
                now
        );
        agents.put(view.id(), view);
        return view;
    }

    public AgentView updateAgent(UpdateAgentInput input, String actor) {
        AgentStore store = agentStoreProvider.getIfAvailable();
        if (store != null) {
            return toView(store.update(
                    input.agentId(),
                    input.name(),
                    input.modelProfile(),
                    input.toolAllowlist(),
                    input.active(),
                    actor
            ));
        }

        AgentView current = agents.get(input.agentId());
        if (current == null) {
            throw new IllegalArgumentException("Agent not found: " + input.agentId());
        }

        AgentView next = new AgentView(
                current.id(),
                current.orgId(),
                current.teamId(),
                input.name() == null || input.name().isBlank() ? current.name() : input.name(),
                current.agentType(),
                input.modelProfile() == null || input.modelProfile().isBlank() ? current.modelProfile() : input.modelProfile(),
                input.toolAllowlist() == null ? current.toolAllowlist() : List.copyOf(input.toolAllowlist()),
                input.active() == null ? current.active() : input.active(),
                current.createdAt(),
                Instant.now()
        );
        agents.put(next.id(), next);
        return next;
    }

    public List<TeamView> teams(UUID orgId, UUID projectId) {
        TeamStore store = teamStoreProvider.getIfAvailable();
        if (store != null) {
            return store.list(orgId, projectId).stream().map(this::toView).toList();
        }

        return teams.values().stream()
                .filter(team -> team.orgId().equals(orgId))
                .filter(team -> projectId == null || team.projectId().equals(projectId))
                .sorted(Comparator.comparing(TeamView::createdAt).reversed())
                .toList();
    }

    public List<AgentView> agents(UUID orgId, UUID teamId) {
        AgentStore store = agentStoreProvider.getIfAvailable();
        if (store != null) {
            return store.list(orgId, teamId).stream().map(this::toView).toList();
        }

        return agents.values().stream()
                .filter(agent -> agent.orgId().equals(orgId))
                .filter(agent -> teamId == null || teamId.equals(agent.teamId()))
                .sorted(Comparator.comparing(AgentView::createdAt).reversed())
                .toList();
    }

    public List<TeamRoleBindingView> roleBindings(UUID teamId) {
        TeamStore store = teamStoreProvider.getIfAvailable();
        if (store != null) {
            return store.listRoleBindings(teamId).stream().map(this::toView).toList();
        }
        Map<String, TeamRoleBindingView> map = roleBindings.get(teamId);
        if (map == null) {
            return List.of();
        }
        List<TeamRoleBindingView> values = new ArrayList<>(map.values());
        values.sort(Comparator.comparing(binding -> binding.role().name()));
        return values;
    }

    public TeamView requireTeam(UUID teamId) {
        TeamStore store = teamStoreProvider.getIfAvailable();
        if (store != null) {
            TeamRecord record = store.find(teamId);
            if (record == null) {
                throw new IllegalArgumentException("Team not found: " + teamId);
            }
            return toView(record);
        }

        TeamView view = teams.get(teamId);
        if (view == null) {
            throw new IllegalArgumentException("Team not found: " + teamId);
        }
        return view;
    }

    public AgentView requireAgent(UUID agentId) {
        AgentStore store = agentStoreProvider.getIfAvailable();
        if (store != null) {
            AgentRecord record = store.find(agentId);
            if (record == null) {
                throw new IllegalArgumentException("Agent not found: " + agentId);
            }
            return toView(record);
        }

        AgentView view = agents.get(agentId);
        if (view == null) {
            throw new IllegalArgumentException("Agent not found: " + agentId);
        }
        return view;
    }

    private TeamView toView(TeamRecord record) {
        return new TeamView(
                record.id(),
                record.orgId(),
                record.projectId(),
                record.name(),
                record.defaultMode(),
                record.riskLevel(),
                record.createdAt(),
                record.updatedAt()
        );
    }

    private AgentView toView(AgentRecord record) {
        return new AgentView(
                record.id(),
                record.orgId(),
                record.teamId(),
                record.name(),
                record.agentType(),
                record.modelProfile(),
                record.toolAllowlist(),
                record.active(),
                record.createdAt(),
                record.updatedAt()
        );
    }

    private TeamRoleBindingView toView(TeamRoleBindingRecord record) {
        return new TeamRoleBindingView(
                record.id(),
                record.teamId(),
                record.role(),
                record.primaryAgentId(),
                record.secondaryAgentId(),
                record.updatedAt()
        );
    }
}
