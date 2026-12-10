--liquibase formatted sql

--changeset naujava-study-notes:2026_12_10_000002_audit_users_and_notes
-- Для старых записей даты и авторы операций неизвестны.
ALTER TABLE users
    ADD COLUMN created_by  TEXT,
    ADD COLUMN modified_by TEXT,
    ADD COLUMN created_at  TIMESTAMPTZ,
    ADD COLUMN modified_at TIMESTAMPTZ;

ALTER TABLE notes
    ADD COLUMN created_by  TEXT,
    ADD COLUMN modified_by TEXT,
    ADD COLUMN created_at  TIMESTAMPTZ,
    ADD COLUMN modified_at TIMESTAMPTZ;

--rollback ALTER TABLE notes DROP COLUMN modified_at, DROP COLUMN created_at, DROP COLUMN modified_by, DROP COLUMN created_by;
--rollback ALTER TABLE users DROP COLUMN modified_at, DROP COLUMN created_at, DROP COLUMN modified_by, DROP COLUMN created_by;
