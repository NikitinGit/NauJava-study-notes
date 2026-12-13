package ru.igornikitin.studynotes.service.note;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import io.github.openspacedrepetition.Card;
import io.github.openspacedrepetition.Rating;
import io.github.openspacedrepetition.Scheduler;
import org.springframework.stereotype.Component;

import ru.igornikitin.studynotes.dto.note.ReviewResultDto;

/**
 * Рассчитывает срок следующего повторения по алгоритму FSRS (Free Spaced Repetition Scheduler).
 * По самооценкам и паузам между ответами FSRS уточняет сложность карточки и устойчивость знания.
 * После первого «Вспомнил» и после каждого «Забыл» действуют фиксированные паузы.
 * В остальных случаях FSRS подбирает интервал, за который вероятность вспомнить ответ
 * по прогнозу снизится до целевого уровня (по умолчанию 90 %).
 */
@Component
public class FsrsIntervalCalculator implements ReviewIntervalCalculator {

    /** Пауза после «Забыл» на любом этапе обучения. */
    private static final Duration RETRY_DELAY = Duration.ofMinutes(20);

    /** Пауза после первого «Вспомнил» при изучении новой карточки. */
    private static final Duration FIRST_SUCCESS_DELAY = Duration.ofHours(1);

    private final Scheduler scheduler = Scheduler.builder()
            .learningSteps(new Duration[]{RETRY_DELAY, FIRST_SUCCESS_DELAY})
            .relearningSteps(new Duration[]{RETRY_DELAY})
            .enableFuzzing(false)
            .build();

    /** Воспроизводит ответы в хронологическом порядке и отсчитывает срок от последнего ответа. */
    @Override
    public Instant calculateNextReviewAt(List<ReviewResultDto> history) {
        if (history.isEmpty()) {
            throw new IllegalArgumentException("Для расчёта срока повторения нужен хотя бы один ответ");
        }
        // В каждом расчёте участвует одна временная карточка. Её ID используется только внутри FSRS.
        final int localCardId = 1;

        Card card = Card.builder().cardId(localCardId).due(history.getFirst().answeredAt()).build();
        for (ReviewResultDto result : history) {
            Rating rating = result.remembered() ? Rating.GOOD : Rating.AGAIN;
            card = scheduler.reviewCard(card, rating, result.answeredAt()).card();
        }
        return card.getDue();
    }
}
