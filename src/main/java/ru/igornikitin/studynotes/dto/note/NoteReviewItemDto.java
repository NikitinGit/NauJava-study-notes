package ru.igornikitin.studynotes.dto.note;

/** Заголовок-вопрос и текст ответа для карточки заметки. */
public record NoteReviewItemDto(Long id, String title, String content) {
}
