--liquibase formatted sql

--changeset naujava-study-notes:2026_12_16_000001_move_next_review_at_after_content runInTransaction:true
-- В PostgreSQL нет AFTER для столбцов. Помещаем срок повторения сразу за content,
-- сохраняя порядок полей аудита и связи notes с другими таблицами.
-- Все USING должны идти в одном ALTER TABLE, чтобы читать исходные значения строки.
ALTER TABLE notes
    ALTER COLUMN created_by     TYPE TIMESTAMPTZ USING next_review_at,
    ALTER COLUMN modified_by    TYPE TEXT        USING created_by,
    ALTER COLUMN created_at     TYPE TEXT        USING modified_by,
    ALTER COLUMN modified_at    TYPE TIMESTAMPTZ USING created_at,
    ALTER COLUMN next_review_at TYPE TIMESTAMPTZ USING modified_at;

ALTER TABLE notes RENAME COLUMN created_by TO next_review_at_after_content;
ALTER TABLE notes RENAME COLUMN modified_by TO created_by;
ALTER TABLE notes RENAME COLUMN created_at TO modified_by;
ALTER TABLE notes RENAME COLUMN modified_at TO created_at;
ALTER TABLE notes RENAME COLUMN next_review_at TO modified_at;
ALTER TABLE notes RENAME COLUMN next_review_at_after_content TO next_review_at;

--rollback ALTER TABLE notes
--rollback     ALTER COLUMN next_review_at TYPE TEXT        USING created_by,
--rollback     ALTER COLUMN created_by     TYPE TEXT        USING modified_by,
--rollback     ALTER COLUMN modified_by    TYPE TIMESTAMPTZ USING created_at,
--rollback     ALTER COLUMN created_at     TYPE TIMESTAMPTZ USING modified_at,
--rollback     ALTER COLUMN modified_at    TYPE TIMESTAMPTZ USING next_review_at;
--rollback ALTER TABLE notes RENAME COLUMN modified_at TO next_review_at_after_audit;
--rollback ALTER TABLE notes RENAME COLUMN created_at TO modified_at;
--rollback ALTER TABLE notes RENAME COLUMN modified_by TO created_at;
--rollback ALTER TABLE notes RENAME COLUMN created_by TO modified_by;
--rollback ALTER TABLE notes RENAME COLUMN next_review_at TO created_by;
--rollback ALTER TABLE notes RENAME COLUMN next_review_at_after_audit TO next_review_at;
