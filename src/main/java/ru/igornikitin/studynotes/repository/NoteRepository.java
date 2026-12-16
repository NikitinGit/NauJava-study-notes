package ru.igornikitin.studynotes.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import ru.igornikitin.studynotes.domain.note.Note;
import ru.igornikitin.studynotes.dto.note.NoteListItemDto;
import ru.igornikitin.studynotes.dto.note.NoteReviewItemDto;
import ru.igornikitin.studynotes.dto.note.ReviewCountDto;

/** Хранение личных заметок и чтение по идентификатору владельца. */
public interface NoteRepository extends Repository<Note, Long> {

    /** Общая выборка для списка и отдельной заметки, включая заметки без тегов. */
    String NOTE_WITH_TAGS_PROJECTION = """
            SELECT NEW ru.igornikitin.studynotes.dto.note.NoteListItemDto(
                note.id, note.title, note.content,
                ARRAY_AGG(tag.id) WITHIN GROUP (ORDER BY tag.name) FILTER (WHERE tag.id IS NOT NULL)
            )
            FROM Note note
            LEFT JOIN NoteTag noteTag ON noteTag.noteId = note.id AND noteTag.ownerId = note.ownerId
            LEFT JOIN Tag tag ON tag.id = noteTag.tagId AND tag.ownerId = noteTag.ownerId
            """;

    /** Заголовок и текст карточки для обоих режимов повторения. */
    String REVIEW_ITEM_PROJECTION = """
            SELECT NEW ru.igornikitin.studynotes.dto.note.NoteReviewItemDto(
                note.id, note.title, note.content
            )
            """;

    /** Для списка и счётчика действует то же правило, что и в {@link Note#isDueForReview(Instant)}. */
    String DUE_NOTES_FILTER = """
            FROM Note note
            WHERE (note.nextReviewAt IS NULL OR note.nextReviewAt <= :now)
            """;

    /**
     * Общий фильтр для выборки и подсчёта заметок владельца.
     * Заметка должна содержать все выбранные теги.
     * Ограничение UNIQUE (note_id, tag_id) позволяет считать
     * совпадения без DISTINCT.
     */
    String OWNER_AND_TAGS_FILTER = """
            WHERE note.ownerId = :ownerId
              AND (:tagCount = 0 OR note.id IN (
                  SELECT matchingNoteTag.noteId
                  FROM NoteTag matchingNoteTag
                  WHERE matchingNoteTag.ownerId = :ownerId AND matchingNoteTag.tagId IN :tagIds
                  GROUP BY matchingNoteTag.noteId
                  HAVING COUNT(matchingNoteTag.tagId) = :tagCount
              ))
            """;

    /** Сохраняет новую или отредактированную заметку. */
    Note save(Note note);

    /** Находит заметку указанного владельца. */
    Optional<Note> findByIdAndOwnerId(Long id, Long ownerId);

    /** Блокирует заметку владельца на время записи ответа, чтобы параллельные расчёты учитывали друг друга. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Note> findForReviewByIdAndOwnerId(Long id, Long ownerId);

    /** Выбирает все карточки владельца независимо от срока повторения. */
    @Query(REVIEW_ITEM_PROJECTION + """
            FROM Note note
            WHERE note.ownerId = :ownerId
            ORDER BY note.id DESC
            """)
    List<NoteReviewItemDto> findNotesForReview(@Param("ownerId") Long ownerId);

    /** Сначала возвращает заметки с самым ранним сроком повторения, затем заметки без срока. */
    @Query(REVIEW_ITEM_PROJECTION + DUE_NOTES_FILTER + """
              AND note.ownerId = :ownerId
            ORDER BY note.nextReviewAt ASC NULLS LAST, note.id ASC
            """)
    List<NoteReviewItemDto> findNotesDueForReview(@Param("ownerId") Long ownerId, @Param("now") Instant now);

    /** Считает доступные для повторения заметки по владельцам одним запросом. */
    @Query("""
            SELECT NEW ru.igornikitin.studynotes.dto.note.ReviewCountDto(note.ownerId, COUNT(note))
            """ + DUE_NOTES_FILTER + """
              AND note.ownerId IN :ownerIds
            GROUP BY note.ownerId
            """)
    List<ReviewCountDto> countNotesDueForReviewByOwners(@Param("ownerIds") Set<Long> ownerIds,
                                                        @Param("now") Instant now);

    /** Выбирает заголовок заметки владельца для подтверждения удаления. */
    @Query("SELECT note.title FROM Note note WHERE note.id = :noteId AND note.ownerId = :ownerId")
    Optional<String> findTitleByIdAndOwnerId(@Param("noteId") Long noteId, @Param("ownerId") Long ownerId);

    /** Удаляет заметку её владельца и возвращает количество удалённых строк. */
    @Modifying
    @Query("DELETE FROM Note note WHERE note.id = :noteId AND note.ownerId = :ownerId")
    int deleteByIdAndOwnerId(@Param("noteId") Long noteId, @Param("ownerId") Long ownerId);

    /** Проверяет наличие заметок у владельца без загрузки их содержимого. */
    boolean existsByOwnerId(Long ownerId);

    /** Проверяет, есть ли у владельца заметка с указанным идентификатором. */
    boolean existsByIdAndOwnerId(Long id, Long ownerId);

    /** Загружает заметку владельца и её теги за один запрос. */
    @Query(NOTE_WITH_TAGS_PROJECTION + """
            WHERE note.id = :noteId AND note.ownerId = :ownerId
            GROUP BY note.id, note.title, note.content
            """)
    Optional<NoteListItemDto> findWithTagsByIdAndOwnerId(@Param("noteId") Long noteId,
                                                        @Param("ownerId") Long ownerId);

    /** Возвращает страницу подходящих заметок со всеми их тегами по алфавиту. */
    @Query(value = NOTE_WITH_TAGS_PROJECTION + OWNER_AND_TAGS_FILTER + """
            GROUP BY note.id, note.title, note.content
            ORDER BY note.id DESC
            """, countQuery = "SELECT COUNT(note) FROM Note note " + OWNER_AND_TAGS_FILTER)
    Page<NoteListItemDto> findByOwnerAndTags(@Param("ownerId") Long ownerId, @Param("tagIds") Set<Long> tagIds,
                                            @Param("tagCount") long tagCount, Pageable pageable);
}
