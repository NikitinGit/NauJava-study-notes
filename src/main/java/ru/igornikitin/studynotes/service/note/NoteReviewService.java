package ru.igornikitin.studynotes.service.note;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.igornikitin.studynotes.domain.note.Note;
import ru.igornikitin.studynotes.domain.note.NoteReview;
import ru.igornikitin.studynotes.dto.note.NoteReviewItemDto;
import ru.igornikitin.studynotes.dto.note.ReviewResultDto;
import ru.igornikitin.studynotes.repository.NoteRepository;
import ru.igornikitin.studynotes.repository.NoteReviewRepository;

/** Повторение личных заметок и сохранение самооценок владельца. */
@Service
@RequiredArgsConstructor
public class NoteReviewService {

    private final NoteRepository noteRepository;
    private final NoteReviewRepository noteReviewRepository;
    private final ReviewIntervalCalculator reviewIntervalCalculator;

    /** Возвращает заметки владельца для режима «Вопрос — ответ». */
    public List<NoteReviewItemDto> findNotesForReview(Long ownerId) {
        return noteRepository.findNotesForReview(ownerId);
    }

    /** Сохраняет ответ владельца и назначает следующий срок только для доступного повторения. */
    @Transactional
    public void record(Long noteId, Long ownerId, boolean remembered) {
        if (noteId == null) {
            throw new NoteNotFoundException();
        }
        Note note = noteRepository.findForReviewByIdAndOwnerId(noteId, ownerId)
                .orElseThrow(NoteNotFoundException::new);
        if (!note.isDueForReview()) {
            return;
        }

        noteReviewRepository.save(NoteReview.record(noteId, remembered));
        List<ReviewResultDto> history = noteReviewRepository.findByNoteIdOrderByAnsweredAtAscIdAsc(noteId);
        note.scheduleNextReview(reviewIntervalCalculator.calculateNextReviewAt(history));
    }
}
