package ru.igornikitin.studynotes.repository;

import java.time.Instant;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import ru.igornikitin.studynotes.domain.note.NoteReview;

/** Хранение отдельных попыток повторения заметки. */
public interface NoteReviewRepository extends Repository<NoteReview, Long> {

    /**
     * Добавляет попытку для заметки владельца. Блокировка ключа защищает от одновременного
     * удаления заметки и допускает редактирование её текста.
     *
     * @return количество добавленных попыток, 0 для чужой или отсутствующей заметки
     */
    @Modifying
    @NativeQuery("""
            INSERT INTO note_reviews (note_id, remembered, answered_at, created_by, modified_by, created_at, modified_at)
            SELECT note.id, :remembered, :answeredAt, :actor, :actor, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
            FROM notes note
            WHERE note.id = :noteId AND note.owner_id = :ownerId
            FOR KEY SHARE OF note
            """)
    int insertForOwnedNote(@Param("noteId") Long noteId, @Param("ownerId") Long ownerId,
                           @Param("remembered") boolean remembered, @Param("answeredAt") Instant answeredAt,
                           @Param("actor") String actor);
}
