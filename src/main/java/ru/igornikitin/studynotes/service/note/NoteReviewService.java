package ru.igornikitin.studynotes.service.note;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.igornikitin.studynotes.domain.note.Note;
import ru.igornikitin.studynotes.domain.note.NoteReview;
import ru.igornikitin.studynotes.dto.note.NoteReviewItemDto;
import ru.igornikitin.studynotes.dto.note.ReviewCountDto;
import ru.igornikitin.studynotes.dto.note.ReviewHistoryItemDto;
import ru.igornikitin.studynotes.dto.note.ReviewResultDto;
import ru.igornikitin.studynotes.dto.note.ReviewStatisticsDto;
import ru.igornikitin.studynotes.repository.NoteRepository;
import ru.igornikitin.studynotes.repository.NoteReviewRepository;

/** Повторение личных заметок и сохранение самооценок владельца. */
@Service
@RequiredArgsConstructor
public class NoteReviewService {

    private final NoteRepository noteRepository;
    private final NoteReviewRepository noteReviewRepository;
    private final ReviewIntervalCalculator reviewIntervalCalculator;
    private final Clock clock;

    /** Возвращает заметки владельца для режима «Вопрос и ответ». */
    public List<NoteReviewItemDto> findNotesForReview(Long ownerId) {
        return noteRepository.findNotesForReview(ownerId);
    }

    /** Возвращает заметки владельца, доступные для повторения на момент запроса. */
    public List<NoteReviewItemDto> findNotesDueForReview(Long ownerId) {
        return noteRepository.findNotesDueForReview(ownerId, clock.instant());
    }

    /** Возвращает начальное значение счётчика при подключении одной вкладки. */
    public long countNotesDueForReview(Long ownerId) {
        return countNotesDueForReviewByOwners(Set.of(ownerId)).get(ownerId);
    }

    /** Возвращает счётчик каждого владельца на один и тот же момент времени. */
    public Map<Long, Long> countNotesDueForReviewByOwners(Set<Long> ownerIds) {
        if (ownerIds.isEmpty()) {
            return Map.of();
        }

        // GROUP BY пропускает владельцев, у которых нет доступных для повторения заметок.
        Map<Long, Long> countsByOwner = HashMap.newHashMap(ownerIds.size());
        ownerIds.forEach(ownerId -> countsByOwner.put(ownerId, 0L));

        List<ReviewCountDto> reviewCounts =
                noteRepository.countNotesDueForReviewByOwners(ownerIds, clock.instant());

        for (ReviewCountDto reviewCount : reviewCounts) {
            countsByOwner.put(reviewCount.ownerId(), reviewCount.count());
        }
        return countsByOwner;
    }

    /** Возвращает статистику повторений владельца за всё время. */
    public ReviewStatisticsDto getStatistics(Long ownerId) {
        return noteReviewRepository.findStatisticsByOwnerId(ownerId);
    }

    /** Возвращает страницу истории повторений по всем заметкам владельца. */
    public List<ReviewHistoryItemDto> findHistory(Long ownerId, Pageable pageable) {
        return noteReviewRepository.findHistoryByOwnerId(ownerId, pageable);
    }

    /** Сохраняет ответ владельца и назначает следующий срок только для доступного повторения. */
    @Transactional
    public void record(Long noteId, Long ownerId, boolean remembered) {
        if (noteId == null) {
            throw new NoteNotFoundException();
        }
        Note note = noteRepository.findForReviewByIdAndOwnerId(noteId, ownerId)
                .orElseThrow(NoteNotFoundException::new);
        Instant answeredAt = clock.instant();
        if (!note.isDueForReview(answeredAt)) {
            return;
        }

        noteReviewRepository.save(NoteReview.record(noteId, remembered, answeredAt));
        List<ReviewResultDto> history = noteReviewRepository.findByNoteIdOrderByAnsweredAtAscIdAsc(noteId);
        note.scheduleNextReview(reviewIntervalCalculator.calculateNextReviewAt(history));
    }
}
