--liquibase formatted sql

--changeset naujava-study-notes:2026_12_14_000002_add_user_role
-- Роль USER получают существующие учётные записи и новые пользователи при регистрации.
ALTER TABLE users
    ADD COLUMN role TEXT NOT NULL DEFAULT 'USER',
    ADD CONSTRAINT ck_users_role CHECK (role IN ('USER', 'ADMIN'));

--rollback ALTER TABLE users DROP COLUMN role;
