package ru.igornikitin.studynotes.dto.tag;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Доступные и выбранные теги на странице «Мои заметки». */
public record TagFilter(Map<Long, String> namesById, Set<Long> selectedIds) {

    /** Возвращает параметры ссылки для выбора или снятия одного тега с сохранением остальных. */
    public Set<Long> idsAfterToggle(Long tagId) {
        Set<Long> ids = new LinkedHashSet<>(selectedIds);
        if (!ids.remove(tagId)) {
            ids.add(tagId);
        }
        return ids;
    }
}
