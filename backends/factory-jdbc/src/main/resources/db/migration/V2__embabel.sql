-- Runs are Embabel agent processes, kept as snapshots, memory contexts are Embabel contexts kept
-- as one document each, and long-term memory is DICE propositions, each a JSON document with the
-- Base64 of its embedding. The boards, contexts and propositions 0.0.13 kept are not carried over.
DROP TABLE context_binding;
DROP TABLE context_entry;
DROP TABLE memory_context;
DROP TABLE memory_entry;
DROP TABLE memory_board;
DROP TABLE proposition;

CREATE TABLE proposition (
    id VARCHAR(200) PRIMARY KEY,
    context_id VARCHAR(200) NOT NULL,
    document TEXT NOT NULL,
    embedding TEXT
);

CREATE INDEX proposition_context ON proposition (context_id);

-- Embabel's schema for JdbcAgentProcessSnapshotStore, from com/embabel/agent/jdbc/schema.sql.
CREATE TABLE agent_process_snapshots (
    process_id   VARCHAR(255) NOT NULL,
    parent_id    VARCHAR(255),
    agent_name   VARCHAR(255) NOT NULL,
    status       VARCHAR(64)  NOT NULL,
    version      BIGINT       NOT NULL,
    content_type VARCHAR(255) NOT NULL,
    payload      BYTEA        NOT NULL,
    created_at   TIMESTAMP    NOT NULL,
    updated_at   TIMESTAMP    NOT NULL,
    CONSTRAINT pk_agent_process_snapshots PRIMARY KEY (process_id)
);

CREATE INDEX idx_agent_process_snapshots_parent_id ON agent_process_snapshots (parent_id);

CREATE INDEX agent_process_snapshots_status ON agent_process_snapshots (status);

CREATE TABLE memory_context (
    context_id VARCHAR(200) PRIMARY KEY,
    version BIGINT NOT NULL,
    document TEXT NOT NULL
);
