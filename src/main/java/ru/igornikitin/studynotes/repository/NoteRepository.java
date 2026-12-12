package ru.igornikitin.studynotes.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.Repository;

import ru.igornikitin.studynotes.domain.note.Note;
import ru.igornikitin.studynotes.dto.note.NoteListItemDto;

/** Хранение личных заметок и чтение по идентификатору владельца. */
public interface NoteRepository extends Repository<Note, Long> {

    /** Сохраняет новую или отредактированную заметку. */
    Note save(Note note);

    /** Находит заметку указанного владельца. */
    Optional<Note> findByIdAndOwnerId(Long id, Long ownerId);

    /** Проверяет, есть ли у владельца заметка с указанным идентификатором. */
    boolean existsByIdAndOwnerId(Long id, Long ownerId);

    /** Выбирает данные для списка заметок владельца в порядке убывания идентификатора. */
    List<NoteListItemDto> findAllByOwnerIdOrderByIdDesc(Long ownerId);
}
