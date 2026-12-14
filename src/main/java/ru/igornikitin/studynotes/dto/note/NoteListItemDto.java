package ru.igornikitin.studynotes.dto.note;

import java.util.List;

/** Заметка и идентификаторы её тегов для списка «Мои заметки». */
public record NoteListItemDto(Long id, String title, String content, List<Long> tagIds) {

    /** При отсутствии тегов ARRAY_AGG возвращает null. */
    public NoteListItemDto(Long id, String title, String content, Long[] tagIds) {
        this(id, title, content, tagIds == null ? List.of() : List.of(tagIds));
    }
}
