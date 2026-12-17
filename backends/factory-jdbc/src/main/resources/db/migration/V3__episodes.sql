-- Episodes: what each step of a finished run did and how it ended, one row each. The id is the SHA-256
-- of where the episode came from, so recording it again inserts nothing. A query reads one partition,
-- a tenant, factory, project, agent and contract version, newest first; the repository a run read is
-- kept but partitions nothing. evidence holds the board sequences that show the episode, and contexts
-- the memory contexts its run published to, each as a JSON array.

CREATE TABLE episode (
    id VARCHAR(64) PRIMARY KEY,
    tenant VARCHAR(200) NOT NULL,
    factory VARCHAR(200) NOT NULL,
    project VARCHAR(200) NOT NULL,
    repository TEXT,
    agent VARCHAR(200) NOT NULL,
    contract_version INTEGER NOT NULL,
    work_id VARCHAR(200) NOT NULL,
    step VARCHAR(120) NOT NULL,
    first_attempt INTEGER NOT NULL,
    last_attempt INTEGER NOT NULL,
    outcome VARCHAR(16) NOT NULL,
    failure_class VARCHAR(200),
    evidence TEXT NOT NULL,
    summary TEXT NOT NULL,
    lesson TEXT,
    contexts TEXT NOT NULL,
    ended_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX episode_partition ON episode (tenant, factory, project, agent, contract_version, ended_at DESC);
