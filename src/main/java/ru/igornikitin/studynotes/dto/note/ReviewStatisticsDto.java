package ru.igornikitin.studynotes.dto.note;

/** Сводка по сохранённым ответам владельца заметок. */
public record ReviewStatisticsDto(long totalAnswers, long rememberedAnswers) {

    /** Возвращает число ответов «Забыл». */
    public long forgottenAnswers() {
        return totalAnswers - rememberedAnswers;
    }

    /** Возвращает долю ответов «Вспомнил» или ноль, если попыток ещё нет. */
    public double successRate() {
        return totalAnswers == 0 ? 0 : (double) rememberedAnswers / totalAnswers;
    }
}
