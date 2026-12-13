--liquibase formatted sql

--changeset naujava-study-notes:2026_12_13_000001_add_next_review_at_to_notes
-- NULL означает, что следующее повторение ещё не назначено.
ALTER TABLE notes
    ADD COLUMN next_review_at TIMESTAMPTZ;

--rollback ALTER TABLE notes DROP COLUMN next_review_at;
