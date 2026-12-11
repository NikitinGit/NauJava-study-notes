package ru.igornikitin.studynotes.service.note;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import ru.igornikitin.studynotes.domain.note.Note;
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
}
