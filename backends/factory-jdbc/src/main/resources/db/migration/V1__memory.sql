CREATE TABLE memory_board (
    work_id VARCHAR(200) PRIMARY KEY,
    head BIGINT NOT NULL
);

CREATE TABLE memory_entry (
    work_id VARCHAR(200) NOT NULL REFERENCES memory_board (work_id),
    sequence BIGINT NOT NULL,
    slice VARCHAR(64) NOT NULL,
    type VARCHAR(128) NOT NULL,
    payload TEXT NOT NULL,
    producer_kind VARCHAR(16) NOT NULL,
    producer_name VARCHAR(200) NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL,
    hidden BOOLEAN NOT NULL,
    PRIMARY KEY (work_id, sequence)
);

CREATE INDEX memory_entry_work_slice ON memory_entry (work_id, slice);

CREATE TABLE memory_context (
    context_id VARCHAR(200) PRIMARY KEY
);

CREATE TABLE context_entry (
    context_id VARCHAR(200) NOT NULL REFERENCES memory_context (context_id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    slice VARCHAR(64) NOT NULL,
    type VARCHAR(128) NOT NULL,
    payload TEXT NOT NULL,
    producer VARCHAR(200) NOT NULL,
    added_at_millis BIGINT NOT NULL,
    PRIMARY KEY (context_id, position)
);

CREATE TABLE context_binding (
    context_id VARCHAR(200) NOT NULL REFERENCES memory_context (context_id) ON DELETE CASCADE,
    name VARCHAR(200) NOT NULL,
    slice VARCHAR(64) NOT NULL,
    type VARCHAR(128) NOT NULL,
    payload TEXT NOT NULL,
    producer VARCHAR(200) NOT NULL,
    added_at_millis BIGINT NOT NULL,
    PRIMARY KEY (context_id, name)
);

CREATE TABLE proposition (
    id UUID PRIMARY KEY,
    context_id VARCHAR(200) NOT NULL,
    subject TEXT NOT NULL,
    text TEXT NOT NULL,
    type VARCHAR(32) NOT NULL,
    confidence DOUBLE PRECISION NOT NULL,
    importance DOUBLE PRECISION NOT NULL,
    decay DOUBLE PRECISION NOT NULL,
    level INTEGER NOT NULL,
    status VARCHAR(32) NOT NULL,
    pinned BOOLEAN NOT NULL,
    reinforce_count INTEGER NOT NULL,
    sources TEXT NOT NULL,
    producer VARCHAR(200) NOT NULL,
    created TIMESTAMPTZ NOT NULL,
    revised TIMESTAMPTZ NOT NULL,
    last_accessed TIMESTAMPTZ NOT NULL
);

CREATE INDEX proposition_context_subject ON proposition (context_id, subject);
CREATE INDEX proposition_context_status ON proposition (context_id, status);

CREATE UNIQUE INDEX proposition_one_active_per_subject ON proposition (context_id, subject)
    WHERE status = 'ACTIVE';

CREATE TABLE improvement_pass (
    id UUID PRIMARY KEY,
    work_id VARCHAR(200) NOT NULL,
    status VARCHAR(32),
    state VARCHAR(16) NOT NULL,
    opened_at TIMESTAMPTZ NOT NULL,
    leased_until TIMESTAMPTZ,
    metrics TEXT
);

CREATE INDEX improvement_pass_state ON improvement_pass (state, opened_at);

CREATE TABLE improvement_turn (
    pass_id UUID NOT NULL REFERENCES improvement_pass (id) ON DELETE CASCADE,
    sequence BIGINT NOT NULL,
    agent VARCHAR(200),
    attempt INTEGER,
    parent_agent VARCHAR(200),
    model VARCHAR(200),
    kind VARCHAR(32) NOT NULL,
    payload TEXT NOT NULL,
    PRIMARY KEY (pass_id, sequence)
);

CREATE TABLE improvement_judgment (
    pass_id UUID NOT NULL REFERENCES improvement_pass (id) ON DELETE CASCADE,
    agent VARCHAR(200) NOT NULL,
    verdict VARCHAR(16) NOT NULL,
    change_kind VARCHAR(32) NOT NULL,
    suggestion TEXT NOT NULL,
    edits TEXT,
    pull_request TEXT,
    publish_note TEXT,
    branch TEXT,
    diff TEXT,
    PRIMARY KEY (pass_id, agent)
);
