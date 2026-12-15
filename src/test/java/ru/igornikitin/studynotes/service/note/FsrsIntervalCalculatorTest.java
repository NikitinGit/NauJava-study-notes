package ru.igornikitin.studynotes.service.note;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import ru.igornikitin.studynotes.dto.note.ReviewResultDto;

/**
 * Проверяет интервалы на контрольных историях для FSRS 1.0.0 с отключённым случайным разбросом.
 * При обновлении библиотеки стоит сверить ожидаемые интервалы в днях с её параметрами.
 */
class FsrsIntervalCalculatorTest {

    /** Начало истории повторений в UTC. */
    private static final Instant FIRST_ANSWER_AT = Instant.parse("2026-12-15T09:00:00Z");

    private final FsrsIntervalCalculator calculator = new FsrsIntervalCalculator();

    @Test
    @DisplayName("Для расчёта срока нужен хотя бы один ответ")
    void rejectsEmptyHistory() {
        assertThatIllegalArgumentException().isThrownBy(() -> calculator.calculateNextReviewAt(List.of()));
    }

    @Test
    @DisplayName("Первое «Вспомнил» назначает повтор через час")
    void schedulesFirstSuccessInOneHour() {
        var history = List.of(new ReviewResultDto(FIRST_ANSWER_AT, true));

        assertThat(calculator.calculateNextReviewAt(history)).isEqualTo(FIRST_ANSWER_AT.plus(Duration.ofHours(1)));
    }

    @Test
    @DisplayName("После каждого «Забыл» при изучении карточки 20 минут отсчитываются от последнего ответа")
    void schedulesEachFailedAttemptFromItsActualTime() {
        var first = new ReviewResultDto(FIRST_ANSWER_AT, false);
        var second = new ReviewResultDto(FIRST_ANSWER_AT.plus(Duration.ofMinutes(35)), false);
        Duration retryDelay = Duration.ofMinutes(20);

        assertThat(calculator.calculateNextReviewAt(List.of(first))).isEqualTo(first.answeredAt().plus(retryDelay));
        assertThat(calculator.calculateNextReviewAt(List.of(first, second)))
                .isEqualTo(second.answeredAt().plus(retryDelay));
    }

    @Test
    @DisplayName("После двух «Вспомнил» с паузой в час FSRS назначает повтор через четыре дня")
    void graduatesAfterTwoSuccessfulAnswers() {
        Instant secondAnswerAt = FIRST_ANSWER_AT.plus(Duration.ofHours(1));
        var history = List.of(
                new ReviewResultDto(FIRST_ANSWER_AT, true),
                new ReviewResultDto(secondAnswerAt, true));

        assertThat(calculator.calculateNextReviewAt(history)).isEqualTo(secondAnswerAt.plus(Duration.ofDays(4)));
    }

    @DisplayName("FSRS учитывает фактическую паузу перед третьим успешным ответом")
    @ParameterizedTest(name = "Пауза {0} дн. → интервал {1} дн.")
    @CsvSource({"4, 14", "7, 19"})
    void usesElapsedTimeBeforeThirdSuccess(long elapsedDays, long expectedIntervalDays) {
        Instant secondAnswerAt = FIRST_ANSWER_AT.plus(Duration.ofHours(1));
        Instant thirdAnswerAt = secondAnswerAt.plus(Duration.ofDays(elapsedDays));
        var history = List.of(
                new ReviewResultDto(FIRST_ANSWER_AT, true),
                new ReviewResultDto(secondAnswerAt, true),
                new ReviewResultDto(thirdAnswerAt, true));

        assertThat(calculator.calculateNextReviewAt(history))
                .isEqualTo(thirdAnswerAt.plus(Duration.ofDays(expectedIntervalDays)));
    }

    @Test
    @DisplayName("Повторный расчёт по той же истории даёт тот же срок")
    void repeatsCalculationWithoutRandomVariation() {
        var history = List.of(
                new ReviewResultDto(FIRST_ANSWER_AT, true),
                new ReviewResultDto(FIRST_ANSWER_AT.plus(Duration.ofDays(2)), true));

        Instant due = calculator.calculateNextReviewAt(history);

        assertThat(calculator.calculateNextReviewAt(history)).isEqualTo(due);
    }

    @Test
    @DisplayName("После перехода к длинным интервалам «Забыл» возвращает повтор через 20 минут")
    void returnsToTwentyMinutesAfterForgettingLearnedCard() {
        Instant secondAnswerAt = FIRST_ANSWER_AT.plus(Duration.ofHours(1));
        Instant forgottenAt = secondAnswerAt.plus(Duration.ofDays(4));
        var history = List.of(
                new ReviewResultDto(FIRST_ANSWER_AT, true),
                new ReviewResultDto(secondAnswerAt, true),
                new ReviewResultDto(forgottenAt, false));

        assertThat(calculator.calculateNextReviewAt(history)).isEqualTo(forgottenAt.plus(Duration.ofMinutes(20)));
    }
}
