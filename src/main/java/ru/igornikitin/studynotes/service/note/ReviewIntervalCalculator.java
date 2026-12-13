package ru.igornikitin.studynotes.service.note;

import java.time.Instant;
import java.util.List;

import ru.igornikitin.studynotes.dto.note.ReviewResultDto;

/** Правило назначения следующего повторения одной заметки. */
public interface ReviewIntervalCalculator {

    /** Принимает историю от первого ответа до текущего включительно. */
    Instant calculateNextReviewAt(List<ReviewResultDto> history);
}
