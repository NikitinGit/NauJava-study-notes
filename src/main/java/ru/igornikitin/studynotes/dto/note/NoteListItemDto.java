package ru.igornikitin.studynotes.dto.note;

import java.util.List;

/** Заметка и названия её тегов для списка «Мои заметки». */
public record NoteListItemDto(Long id, String title, String content, List<String> tagNames) {

    /** При отсутствии тегов ARRAY_AGG возвращает null. */
    public NoteListItemDto(Long id, String title, String content, String[] tagNames) {
        this(id, title, content, tagNames == null ? List.of() : List.of(tagNames));
    }
}
