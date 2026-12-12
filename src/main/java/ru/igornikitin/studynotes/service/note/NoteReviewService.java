package ru.igornikitin.studynotes.service.note;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.igornikitin.studynotes.domain.note.NoteReview;
import ru.igornikitin.studynotes.dto.note.NoteReviewItemDto;
import ru.igornikitin.studynotes.repository.NoteRepository;
import ru.igornikitin.studynotes.repository.NoteReviewRepository;

/** Повторение личных заметок и сохранение самооценок владельца. */
@Service
@RequiredArgsConstructor
public class NoteReviewService {

    private final NoteRepository noteRepository;
    private final NoteReviewRepository noteReviewRepository;

    /** Возвращает заметки владельца для режима «Вопрос — ответ». */
    public List<NoteReviewItemDto> findNotesForReview(Long ownerId) {
        return noteRepository.findNotesForReview(ownerId);
    }

    /** Добавляет новую попытку, если в заметке владельца по-прежнему есть текст ответа. */
    @Transactional
    public void record(Long noteId, Long ownerId, boolean remembered) {
        String content = noteRepository.lockContentForReview(noteId, ownerId).orElseThrow(NoteNotFoundException::new);
        if (!content.isBlank()) {
            noteReviewRepository.save(NoteReview.record(noteId, remembered));
        }
    }
}
