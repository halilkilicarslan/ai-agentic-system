package com.agenticsystem.app.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "backend")
public class BackendProperties {
    private final Security security = new Security();
    private final Graphql graphql = new Graphql();
    private final Kafka kafka = new Kafka();
    private final Budget budget = new Budget();
    private final Reconcile reconcile = new Reconcile();
    private final Outbox outbox = new Outbox();
    private final Ops ops = new Ops();

    public Security getSecurity() {
        return security;
    }

    public Graphql getGraphql() {
        return graphql;
    }

    public Kafka getKafka() {
        return kafka;
    }

    public Budget getBudget() {
        return budget;
    }

    public Reconcile getReconcile() {
        return reconcile;
    }

    public Outbox getOutbox() {
        return outbox;
    }

    public Ops getOps() {
        return ops;
    }

    public static class Security {
        private String jwtSecret = "dev-local-secret-change-me";
        private boolean requireMtlsForInternal = true;
        private boolean allowMtlsHeaderEmulation = false;

        public String getJwtSecret() {
            return jwtSecret;
        }

        public void setJwtSecret(String jwtSecret) {
            this.jwtSecret = jwtSecret;
        }

        public boolean isRequireMtlsForInternal() {
            return requireMtlsForInternal;
        }

        public void setRequireMtlsForInternal(boolean requireMtlsForInternal) {
            this.requireMtlsForInternal = requireMtlsForInternal;
        }

        public boolean isAllowMtlsHeaderEmulation() {
            return allowMtlsHeaderEmulation;
        }

        public void setAllowMtlsHeaderEmulation(boolean allowMtlsHeaderEmulation) {
            this.allowMtlsHeaderEmulation = allowMtlsHeaderEmulation;
        }
    }

    public static class Graphql {
        private boolean requirePersistedQueries = true;
        private int depth = 10;
        private int complexity = 1000;
        private int userRateLimitPerSecond = 10;
        private int orgRateLimitPerSecond = 100;
        private int userMutationRateLimitPerSecond = 5;
        private int orgMutationRateLimitPerSecond = 50;

        public boolean isRequirePersistedQueries() {
            return requirePersistedQueries;
        }

        public void setRequirePersistedQueries(boolean requirePersistedQueries) {
            this.requirePersistedQueries = requirePersistedQueries;
        }

        public int getDepth() {
            return depth;
        }

        public void setDepth(int depth) {
            this.depth = depth;
        }

        public int getComplexity() {
            return complexity;
        }

        public void setComplexity(int complexity) {
            this.complexity = complexity;
        }

        public int getUserRateLimitPerSecond() {
            return userRateLimitPerSecond;
        }

        public void setUserRateLimitPerSecond(int userRateLimitPerSecond) {
            this.userRateLimitPerSecond = userRateLimitPerSecond;
        }

        public int getOrgRateLimitPerSecond() {
            return orgRateLimitPerSecond;
        }

        public void setOrgRateLimitPerSecond(int orgRateLimitPerSecond) {
            this.orgRateLimitPerSecond = orgRateLimitPerSecond;
        }

        public int getUserMutationRateLimitPerSecond() {
            return userMutationRateLimitPerSecond;
        }

        public void setUserMutationRateLimitPerSecond(int userMutationRateLimitPerSecond) {
            this.userMutationRateLimitPerSecond = userMutationRateLimitPerSecond;
        }

        public int getOrgMutationRateLimitPerSecond() {
            return orgMutationRateLimitPerSecond;
        }

        public void setOrgMutationRateLimitPerSecond(int orgMutationRateLimitPerSecond) {
            this.orgMutationRateLimitPerSecond = orgMutationRateLimitPerSecond;
        }
    }

    public static class Kafka {
        private final Signing signing = new Signing();
        private final Consumer consumer = new Consumer();

        public Signing getSigning() {
            return signing;
        }

        public Consumer getConsumer() {
            return consumer;
        }

        public static class Signing {
            private String secret = "dev-local-secret-change-me";
            private String kid = "local-kid";

            public String getSecret() {
                return secret;
            }

            public void setSecret(String secret) {
                this.secret = secret;
            }

            public String getKid() {
                return kid;
            }

            public void setKid(String kid) {
                this.kid = kid;
            }
        }

        public static class Consumer {
            private int maxRetries = 3;
            private boolean dlqEnabled = true;

            public int getMaxRetries() {
                return maxRetries;
            }

            public void setMaxRetries(int maxRetries) {
                this.maxRetries = maxRetries;
            }

            public boolean isDlqEnabled() {
                return dlqEnabled;
            }

            public void setDlqEnabled(boolean dlqEnabled) {
                this.dlqEnabled = dlqEnabled;
            }
        }
    }

    public static class Budget {
        private long redisTimeoutMs = 500;
        private int orgHardLimit = 50;
        private int globalHardLimit = 500;
        private long reservationTokenBudget = 10_000;

        public long getRedisTimeoutMs() {
            return redisTimeoutMs;
        }

        public void setRedisTimeoutMs(long redisTimeoutMs) {
            this.redisTimeoutMs = redisTimeoutMs;
        }

        public int getOrgHardLimit() {
            return orgHardLimit;
        }

        public void setOrgHardLimit(int orgHardLimit) {
            this.orgHardLimit = orgHardLimit;
        }

        public int getGlobalHardLimit() {
            return globalHardLimit;
        }

        public void setGlobalHardLimit(int globalHardLimit) {
            this.globalHardLimit = globalHardLimit;
        }

        public long getReservationTokenBudget() {
            return reservationTokenBudget;
        }

        public void setReservationTokenBudget(long reservationTokenBudget) {
            this.reservationTokenBudget = reservationTokenBudget;
        }
    }

    public static class Reconcile {
        private String cron = "0 5 * * * *";

        public String getCron() {
            return cron;
        }

        public void setCron(String cron) {
            this.cron = cron;
        }
    }

    public static class Outbox {
        private long pollIntervalMs = 2000;
        private int batchSize = 100;

        public long getPollIntervalMs() {
            return pollIntervalMs;
        }

        public void setPollIntervalMs(long pollIntervalMs) {
            this.pollIntervalMs = pollIntervalMs;
        }

        public int getBatchSize() {
            return batchSize;
        }

        public void setBatchSize(int batchSize) {
            this.batchSize = batchSize;
        }
    }

    public static class Ops {
        private int maxDlqRedriveBatch = 1000;

        public int getMaxDlqRedriveBatch() {
            return maxDlqRedriveBatch;
        }

        public void setMaxDlqRedriveBatch(int maxDlqRedriveBatch) {
            this.maxDlqRedriveBatch = maxDlqRedriveBatch;
        }
    }
}
