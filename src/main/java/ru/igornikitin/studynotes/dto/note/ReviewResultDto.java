package ru.igornikitin.studynotes.dto.note;

import java.time.Instant;

/** Фактическое время ответа и самооценка для расчёта интервала повторения. */
public record ReviewResultDto(Instant answeredAt, boolean remembered) {
}
