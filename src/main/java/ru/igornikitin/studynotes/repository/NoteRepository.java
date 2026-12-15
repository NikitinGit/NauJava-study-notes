package ru.igornikitin.studynotes.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.persistence.LockModeType;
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

    /** Проверяет, есть ли у владельца заметка с указанным идентификатором. */
    boolean existsByIdAndOwnerId(Long id, Long ownerId);

    /**
     * Считает только совпавшие теги, а в список включает все теги заметки по алфавиту.
     * Каждая пара заметки и тега уникальна, поэтому число совпадений должно равняться размеру фильтра.
     */
    @Query("""
            SELECT NEW ru.igornikitin.studynotes.dto.note.NoteListItemDto(
                note.id, note.title, note.content,
                ARRAY_AGG(tag.id) WITHIN GROUP (ORDER BY tag.name) FILTER (WHERE tag.id IS NOT NULL)
            )
            FROM Note note
            LEFT JOIN NoteTag noteTag ON noteTag.noteId = note.id AND noteTag.ownerId = note.ownerId
            LEFT JOIN Tag tag ON tag.id = noteTag.tagId AND tag.ownerId = noteTag.ownerId
            WHERE note.ownerId = :ownerId
            GROUP BY note.id, note.title, note.content
            HAVING COUNT(tag.id) FILTER (WHERE tag.id IN :tagIds) = :tagCount
            ORDER BY note.id DESC
            """)
    List<NoteListItemDto> findByOwnerAndTags(@Param("ownerId") Long ownerId, @Param("tagIds") Set<Long> tagIds,
                                            @Param("tagCount") long tagCount);
}
