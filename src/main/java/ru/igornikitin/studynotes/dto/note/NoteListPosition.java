package ru.igornikitin.studynotes.dto.note;

import java.util.Set;

import org.springframework.web.util.UriComponentsBuilder;

/** Страница и фильтр для возврата из формы. Поле tagIds в самой форме содержит теги заметки. */
public record NoteListPosition(Integer page, Set<Long> filterTagIds) {

    /** При прямом открытии формы возвращаемся в начало списка без фильтра. */
    public NoteListPosition {
        page = page == null ? 1 : Math.max(1, page);
        filterTagIds = filterTagIds == null ? Set.of() : filterTagIds;
    }

    /** Формирует адрес списка только из номера страницы и идентификаторов выбранных тегов. */
    public String listUrl() {
        var url = UriComponentsBuilder.fromPath("/notes");
        if (!filterTagIds.isEmpty()) {
            url.queryParam("tagIds", filterTagIds);
        }
        if (page > 1) {
            url.queryParam("page", page);
        }
        return url.toUriString();
    }
}
