-- The gateway's per-request usage ledger.
--
-- This is the system of record for what the organisation actually spent, and
-- the only place the high-cardinality attribution lives: tenant, application
-- and principal are deliberately excluded from metric tags, because putting an
-- unbounded dimension on a time series is how a monitoring bill overtakes the
-- AI bill it was meant to watch. They belong here, where a relational store
-- handles them without complaint.

CREATE TABLE IF NOT EXISTS gateway_usage_ledger (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    request_id          VARCHAR(64)   NOT NULL,
    occurred_at         TIMESTAMPTZ   NOT NULL,

    -- Attribution. Only application_id is mandatory: a platform-initiated call
    -- has no tenant and no end user, and forcing a synthetic value for those
    -- would corrupt every chargeback query that groups by them.
    tenant_id           VARCHAR(128),
    application_id      VARCHAR(128)  NOT NULL,
    use_case            VARCHAR(128),
    environment         VARCHAR(32),
    region              VARCHAR(32),
    principal_id        VARCHAR(256),

    -- What served it. model_profile is what the caller asked for; provider,
    -- deployment and model are what the gateway chose. Keeping all four is what
    -- lets "did moving enterprise-chat to Bedrock change our costs?" be answered
    -- from this table alone.
    model_profile       VARCHAR(128)  NOT NULL,
    provider_id         VARCHAR(64)   NOT NULL,
    deployment_id       VARCHAR(128)  NOT NULL,
    model               VARCHAR(256)  NOT NULL,

    input_tokens        BIGINT        NOT NULL DEFAULT 0,
    output_tokens       BIGINT        NOT NULL DEFAULT 0,
    cached_input_tokens BIGINT        NOT NULL DEFAULT 0,
    cache_write_tokens  BIGINT        NOT NULL DEFAULT 0,
    reasoning_tokens    BIGINT        NOT NULL DEFAULT 0,

    -- NUMERIC(24, 10) matches CostEstimate.SCALE exactly. A narrower scale would
    -- silently round every row, and at volume those roundings are the difference
    -- between two teams' chargeback figures agreeing and not.
    total_cost          NUMERIC(24, 10) NOT NULL DEFAULT 0,
    currency            CHAR(3)       NOT NULL DEFAULT 'USD',

    latency_millis      BIGINT        NOT NULL DEFAULT 0,
    attempts            INTEGER       NOT NULL DEFAULT 1,
    failed_over         BOOLEAN       NOT NULL DEFAULT FALSE,
    finish_reason       VARCHAR(32)
);

-- Chargeback reporting is always "this tenant, this month", so the index leads
-- with tenant and time. Without it, every monthly report is a full scan of a
-- table that grows by one row per AI request in the organisation.
CREATE INDEX IF NOT EXISTS idx_ledger_tenant_time
    ON gateway_usage_ledger (tenant_id, occurred_at DESC);

CREATE INDEX IF NOT EXISTS idx_ledger_application_time
    ON gateway_usage_ledger (application_id, occurred_at DESC);

-- For capacity and vendor-commitment reporting: what went to which provider.
CREATE INDEX IF NOT EXISTS idx_ledger_provider_time
    ON gateway_usage_ledger (provider_id, occurred_at DESC);

-- Not unique. A request id can legitimately appear more than once if the
-- Runtime Service retries a request the gateway had already served but whose
-- response was lost in transit; both attempts really were billed, and a unique
-- constraint would drop the second and understate the bill.
CREATE INDEX IF NOT EXISTS idx_ledger_request
    ON gateway_usage_ledger (request_id);
