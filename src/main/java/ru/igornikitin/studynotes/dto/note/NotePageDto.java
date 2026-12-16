package ru.igornikitin.studynotes.dto.note;

import java.util.List;

import ru.igornikitin.studynotes.dto.Pagination;

/** Страница личных заметок с учётом текущего фильтра. */
public record NotePageDto(List<NoteListItemDto> notes, Pagination pagination) {

    /** Число заметок на странице в веб-интерфейсе и API. */
    public static final int PAGE_SIZE = 10;

    /** Верхняя граница номера страницы с учётом ограничения JPA на смещение. */
    public static final int MAX_PAGE = Integer.MAX_VALUE / PAGE_SIZE;
}
