package ru.igornikitin.studynotes.dto.note;

/** Идентификатор, заголовок и текст заметки в списке пользователя. */
public record NoteListItemDto(Long id, String title, String content) {
}
