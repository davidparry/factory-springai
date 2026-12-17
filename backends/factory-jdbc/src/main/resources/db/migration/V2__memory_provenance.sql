-- Where memory comes from: the authority a proposition was stated with and the time it held, and the
-- board entry a context entry was promoted from. Every column is nullable, so a row written under V1
-- still reads: a proposition without an authority takes its producer's, one without a start holds
-- from its creation, and a context entry without an origin was written in place.

-- The authority a proposition was stated with, and when it held; valid_to stays null while it holds.
ALTER TABLE proposition
    ADD COLUMN authority VARCHAR(32),
    ADD COLUMN valid_from TIMESTAMPTZ,
    ADD COLUMN valid_to TIMESTAMPTZ;

-- The board entry a context entry was promoted from, null for an entry written in place.
ALTER TABLE context_entry
    ADD COLUMN origin_work VARCHAR(200),
    ADD COLUMN origin_sequence BIGINT;

-- The same for the entry a binding names.
ALTER TABLE context_binding
    ADD COLUMN origin_work VARCHAR(200),
    ADD COLUMN origin_sequence BIGINT;
