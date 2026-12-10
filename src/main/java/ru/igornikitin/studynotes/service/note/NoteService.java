package ru.igornikitin.studynotes.service.note;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import ru.igornikitin.studynotes.domain.note.Note;
import ru.igornikitin.studynotes.repository.NoteRepository;

/** Операции с личными заметками пользователя. */
@Service
@RequiredArgsConstructor
public class NoteService {

    private final NoteRepository noteRepository;

    /** Создаёт заметку для указанного владельца. */
    public void create(Long ownerId, String title, String content) {
        noteRepository.save(Note.create(ownerId, title, content));
    }
}
