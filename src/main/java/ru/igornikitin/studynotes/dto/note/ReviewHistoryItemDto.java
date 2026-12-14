package ru.igornikitin.studynotes.dto.note;

import java.time.Instant;

/** Сохранённая попытка с текущим заголовком заметки для истории повторений. */
public record ReviewHistoryItemDto(Long noteId, String title, Instant answeredAt, boolean remembered) {
}
