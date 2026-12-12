package ru.igornikitin.studynotes.service.note;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.igornikitin.studynotes.domain.note.Note;
import ru.igornikitin.studynotes.dto.note.NoteForm;
import ru.igornikitin.studynotes.dto.note.NoteListItemDto;
import ru.igornikitin.studynotes.repository.NoteRepository;

/** Операции с личными заметками пользователя. */
@Service
@RequiredArgsConstructor
public class NoteService {

    private final NoteRepository noteRepository;

    /** Возвращает данные для списка заметок владельца, начиная с последней добавленной. */
    public List<NoteListItemDto> findAllByOwnerId(Long ownerId) {
        return noteRepository.findAllByOwnerIdOrderByIdDesc(ownerId);
    }

    /** Создаёт заметку для указанного владельца. */
    public void create(Long ownerId, String title, String content) {
        noteRepository.save(Note.create(ownerId, title, content));
    }

    /** Заполняет форму редактирования значениями из заметки владельца. */
    public NoteForm getEditForm(Long noteId, Long ownerId) {
        Note note = getOwnedNote(noteId, ownerId);
        NoteForm form = new NoteForm();
        form.setTitle(note.getTitle());
        form.setContent(note.getContent());
        return form;
    }

    /** Проверяет доступ перед повторным показом формы с введёнными пользователем данными. */
    public void requireOwnership(Long noteId, Long ownerId) {
        if (!noteRepository.existsByIdAndOwnerId(noteId, ownerId)) {
            throw new NoteNotFoundException();
        }
    }

    /** Изменяет заголовок и текст заметки владельца в одной транзакции. */
    @Transactional
    public void update(Long noteId, Long ownerId, String title, String content) {
        getOwnedNote(noteId, ownerId).edit(title, content);
    }

    /** Возвращает заголовок личной заметки для страницы подтверждения. */
    public String getTitleForDeletion(Long noteId, Long ownerId) {
        return noteRepository.findTitleByIdAndOwnerId(noteId, ownerId).orElseThrow(NoteNotFoundException::new);
    }

    /** Удаляет заметку или сообщает, что у владельца нет записи с таким идентификатором. */
    @Transactional
    public void delete(Long noteId, Long ownerId) {
        if (noteRepository.deleteByIdAndOwnerId(noteId, ownerId) == 0) {
            throw new NoteNotFoundException();
        }
    }

    /** Возвращает заметку, доступную указанному владельцу. */
    private Note getOwnedNote(Long noteId, Long ownerId) {
        return noteRepository.findByIdAndOwnerId(noteId, ownerId).orElseThrow(NoteNotFoundException::new);
    }
}
