package com.agenticsystem.app.config;

import com.agenticsystem.adapters.budget.BudgetJdbcStore;
import com.agenticsystem.adapters.dlq.DlqJdbcStore;
import com.agenticsystem.adapters.execution.ExecutionJdbcStore;
import com.agenticsystem.adapters.forensics.ForensicsJdbcStore;
import com.agenticsystem.adapters.outbox.OutboxJdbcStore;
import com.agenticsystem.adapters.policybinding.PolicyBindingAuditJdbcStore;
import com.agenticsystem.adapters.pq.PqRegistryJdbcStore;
import com.agenticsystem.adapters.pq.TenantSessionConfigurer;
import com.agenticsystem.adapters.provider.ProviderPolicyJdbcStore;
import com.agenticsystem.adapters.agent.AgentJdbcStore;
import com.agenticsystem.adapters.task.ApprovalJdbcStore;
import com.agenticsystem.adapters.task.ExecutionPlanJdbcStore;
import com.agenticsystem.adapters.task.RoutingRuleJdbcStore;
import com.agenticsystem.adapters.task.TaskEventJdbcStore;
import com.agenticsystem.adapters.task.TaskJdbcStore;
import com.agenticsystem.adapters.team.TeamJdbcStore;
import com.agenticsystem.adapters.security.EnvelopeSigner;
import com.agenticsystem.adapters.security.KafkaEnvelopeValidator;
import com.agenticsystem.adapters.security.SignatureVerifier;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;

@Configuration
@EnableConfigurationProperties(BackendProperties.class)
public class AdapterBeansConfig {

    @Bean
    public ExecutionJdbcStore executionJdbcStore(JdbcTemplate jdbcTemplate) {
        return new ExecutionJdbcStore(jdbcTemplate);
    }

    @Bean
    public PqRegistryJdbcStore pqRegistryJdbcStore(JdbcTemplate jdbcTemplate) {
        return new PqRegistryJdbcStore(jdbcTemplate);
    }

    @Bean
    public BudgetJdbcStore budgetJdbcStore(JdbcTemplate jdbcTemplate) {
        return new BudgetJdbcStore(jdbcTemplate);
    }

    @Bean
    public ProviderPolicyJdbcStore providerPolicyJdbcStore(JdbcTemplate jdbcTemplate) {
        return new ProviderPolicyJdbcStore(jdbcTemplate);
    }

    @Bean
    public ForensicsJdbcStore forensicsJdbcStore(JdbcTemplate jdbcTemplate) {
        return new ForensicsJdbcStore(jdbcTemplate);
    }

    @Bean
    public TeamJdbcStore teamJdbcStore(JdbcTemplate jdbcTemplate) {
        return new TeamJdbcStore(jdbcTemplate);
    }

    @Bean
    public AgentJdbcStore agentJdbcStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        return new AgentJdbcStore(jdbcTemplate, objectMapper);
    }

    @Bean
    public TaskJdbcStore taskJdbcStore(JdbcTemplate jdbcTemplate) {
        return new TaskJdbcStore(jdbcTemplate);
    }

    @Bean
    public ExecutionPlanJdbcStore executionPlanJdbcStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        return new ExecutionPlanJdbcStore(jdbcTemplate, objectMapper);
    }

    @Bean
    public RoutingRuleJdbcStore routingRuleJdbcStore(JdbcTemplate jdbcTemplate) {
        return new RoutingRuleJdbcStore(jdbcTemplate);
    }

    @Bean
    public ApprovalJdbcStore approvalJdbcStore(JdbcTemplate jdbcTemplate) {
        return new ApprovalJdbcStore(jdbcTemplate);
    }

    @Bean
    public TaskEventJdbcStore taskEventJdbcStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        return new TaskEventJdbcStore(jdbcTemplate, objectMapper);
    }

    @Bean
    public PolicyBindingAuditJdbcStore policyBindingAuditJdbcStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        return new PolicyBindingAuditJdbcStore(jdbcTemplate, objectMapper);
    }

    @Bean
    public OutboxJdbcStore outboxJdbcStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        return new OutboxJdbcStore(jdbcTemplate, objectMapper);
    }

    @Bean
    public DlqJdbcStore dlqJdbcStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        return new DlqJdbcStore(jdbcTemplate, objectMapper);
    }

    @Bean
    public TenantSessionConfigurer tenantSessionConfigurer(JdbcTemplate jdbcTemplate) {
        return new TenantSessionConfigurer(jdbcTemplate);
    }

    @Bean
    public EnvelopeSigner envelopeSigner() {
        return new EnvelopeSigner();
    }

    @Bean
    public SignatureVerifier signatureVerifier(BackendProperties properties) {
        return new SignatureVerifier(Map.of(
                properties.getKafka().getSigning().getKid(),
                properties.getKafka().getSigning().getSecret()
        ));
    }

    @Bean
    public KafkaEnvelopeValidator kafkaEnvelopeValidator(SignatureVerifier signatureVerifier) {
        return new KafkaEnvelopeValidator(signatureVerifier);
    }
}
