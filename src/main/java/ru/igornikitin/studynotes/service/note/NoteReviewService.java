package ru.igornikitin.studynotes.service.note;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.AuditorAware;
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
    private final AuditorAware<String> auditActorProvider;

    /** Возвращает заметки владельца для режима «Вопрос — ответ». */
    public List<NoteReviewItemDto> findNotesForReview(Long ownerId) {
        return noteRepository.findNotesForReview(ownerId);
    }

    /** Записывает попытку повторения заметки её владельцем. */
    @Transactional
    public void record(Long noteId, Long ownerId, boolean remembered) {
        if (noteId == null) {
            throw new NoteNotFoundException();
        }
        NoteReview review = NoteReview.record(noteId, remembered);
        String actor = auditActorProvider.getCurrentAuditor()
                .orElseThrow(() -> new IllegalStateException("Не удалось определить автора попытки повторения"));
        int inserted = noteReviewRepository.insertForOwnedNote(review.getNoteId(), ownerId, review.isRemembered(),
                review.getAnsweredAt(), actor);
        if (inserted == 0) {
            throw new NoteNotFoundException();
        }
    }
}
