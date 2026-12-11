package ru.igornikitin.studynotes.dto.note;

/** Заголовок и текст одной заметки в списке пользователя. */
public record NoteListItemDto(String title, String content) {
}
