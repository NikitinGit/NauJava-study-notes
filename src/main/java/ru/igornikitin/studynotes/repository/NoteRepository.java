package ru.igornikitin.studynotes.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import ru.igornikitin.studynotes.domain.note.Note;
import ru.igornikitin.studynotes.dto.note.NoteListItemDto;
import ru.igornikitin.studynotes.dto.note.NoteReviewItemDto;

/** Хранение личных заметок и чтение по идентификатору владельца. */
public interface NoteRepository extends Repository<Note, Long> {

    /** Сохраняет новую или отредактированную заметку. */
    Note save(Note note);

    /** Находит заметку указанного владельца. */
    Optional<Note> findByIdAndOwnerId(Long id, Long ownerId);

    /** Читает ответ владельца и удерживает заметку от правок и удаления до записи попытки. */
    @NativeQuery("""
            SELECT content FROM notes
            WHERE id = :noteId AND owner_id = :ownerId
            FOR SHARE
            """)
    Optional<String> lockContentForReview(@Param("noteId") Long noteId, @Param("ownerId") Long ownerId);

    /** Выбирает заголовки и тексты заметок владельца для повторения. */
    @Query(value = """
            SELECT NEW ru.igornikitin.studynotes.dto.note.NoteReviewItemDto(
                note.id, note.title, note.content
            )
            FROM Note note
            WHERE note.ownerId = :ownerId
            ORDER BY note.id DESC
            """)
    List<NoteReviewItemDto> findNotesForReview(@Param("ownerId") Long ownerId);

    /** Выбирает заголовок заметки владельца для подтверждения удаления. */
    @Query("SELECT note.title FROM Note note WHERE note.id = :noteId AND note.ownerId = :ownerId")
    Optional<String> findTitleByIdAndOwnerId(@Param("noteId") Long noteId, @Param("ownerId") Long ownerId);

    /** Удаляет заметку её владельца и возвращает количество удалённых строк. */
    @Modifying
    @Query("DELETE FROM Note note WHERE note.id = :noteId AND note.ownerId = :ownerId")
    int deleteByIdAndOwnerId(@Param("noteId") Long noteId, @Param("ownerId") Long ownerId);

    /** Проверяет, есть ли у владельца заметка с указанным идентификатором. */
    boolean existsByIdAndOwnerId(Long id, Long ownerId);

    /** Выбирает данные для списка заметок владельца в порядке убывания идентификатора. */
    List<NoteListItemDto> findAllByOwnerIdOrderByIdDesc(Long ownerId);
}
