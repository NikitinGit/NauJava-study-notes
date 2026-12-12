package ru.igornikitin.studynotes.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import ru.igornikitin.studynotes.domain.note.Note;
import ru.igornikitin.studynotes.dto.note.NoteListItemDto;

/** Хранение личных заметок и чтение по идентификатору владельца. */
public interface NoteRepository extends Repository<Note, Long> {

    /** Сохраняет новую или отредактированную заметку. */
    Note save(Note note);

    /** Находит заметку указанного владельца. */
    Optional<Note> findByIdAndOwnerId(Long id, Long ownerId);

    /** Выбирает заголовок заметки владельца для подтверждения удаления. */
    @Query("select note.title from Note note where note.id = :noteId and note.ownerId = :ownerId")
    Optional<String> findTitleByIdAndOwnerId(@Param("noteId") Long noteId, @Param("ownerId") Long ownerId);

    /** Удаляет заметку её владельца и возвращает количество удалённых строк. */
    @Modifying
    @Query("delete from Note note where note.id = :noteId and note.ownerId = :ownerId")
    int deleteByIdAndOwnerId(@Param("noteId") Long noteId, @Param("ownerId") Long ownerId);

    /** Проверяет, есть ли у владельца заметка с указанным идентификатором. */
    boolean existsByIdAndOwnerId(Long id, Long ownerId);

    /** Выбирает данные для списка заметок владельца в порядке убывания идентификатора. */
    List<NoteListItemDto> findAllByOwnerIdOrderByIdDesc(Long ownerId);
}
