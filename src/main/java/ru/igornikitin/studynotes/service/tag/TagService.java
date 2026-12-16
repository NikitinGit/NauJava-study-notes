package ru.igornikitin.studynotes.service.tag;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.AuditorAware;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.igornikitin.studynotes.domain.tag.Tag;
import ru.igornikitin.studynotes.dto.tag.TagDto;
import ru.igornikitin.studynotes.dto.tag.TagFilter;
import ru.igornikitin.studynotes.repository.TagRepository;

/** Создание и получение личных тегов пользователя. */
@Service
@RequiredArgsConstructor
public class TagService {

    private final TagRepository tagRepository;
    private final AuditorAware<String> auditActorProvider;

    /** Возвращает теги владельца в алфавитном порядке. */
    public List<TagDto> findAllByOwnerId(Long ownerId) {
        return tagRepository.findAllByOwnerIdOrderByNameAsc(ownerId);
    }

    /** Проверяет фильтр, когда клиенту не нужен полный список тегов. */
    public void requireOwnership(Long ownerId, Set<Long> tagIds) {
        if (!tagIds.isEmpty() && tagRepository.countByOwnerIdAndIdIn(ownerId, tagIds) != tagIds.size()) {
            throw new TagNotFoundException();
        }
    }

    /** Собирает фильтр из личных тегов и проверяет их принадлежность без дополнительных запросов. */
    public TagFilter getFilter(Long ownerId, Set<Long> selectedIds) {
        Map<Long, String> namesById = new LinkedHashMap<>();
        for (TagDto tag : findAllByOwnerId(ownerId)) {
            namesById.put(tag.id(), tag.name());
        }
        if (!namesById.keySet().containsAll(selectedIds)) {
            throw new TagNotFoundException();
        }
        return new TagFilter(namesById, selectedIds);
    }

    /** Проверяет выбранные теги до создания новых и объединяет совпадения по идентификатору. */
    @Transactional
    public List<Tag> resolveForNote(Long ownerId, Set<Long> tagIds, Set<String> newTagNames) {
        Map<Long, Tag> tagsById = new LinkedHashMap<>();
        if (!tagIds.isEmpty()) {
            for (Tag tag : tagRepository.findAllByOwnerIdAndIdIn(ownerId, tagIds)) {
                tagsById.put(tag.getId(), tag);
            }
            if (tagsById.size() != tagIds.size()) {
                throw new TagNotFoundException();
            }
        }
        for (String name : newTagNames) {
            if (!name.isBlank()) {
                Tag tag = getOrCreateTag(ownerId, name);
                tagsById.put(tag.getId(), tag);
            }
        }
        return List.copyOf(tagsById.values());
    }

    /** Возвращает сохранённый тег, в том числе при одновременном создании из разных вкладок. */
    private Tag getOrCreateTag(Long ownerId, String name) {
        Tag tag = Tag.create(ownerId, name);
        String actor = auditActorProvider.getCurrentAuditor()
                .orElseThrow(() -> new IllegalStateException("Не удалось определить автора тега"));

        tagRepository.insertIfAbsent(ownerId, tag.getName(), actor);
        return tagRepository.findByOwnerIdAndNameIgnoreCase(ownerId, tag.getName())
                .orElseThrow(() -> new IllegalStateException("Не удалось получить тег после сохранения"));
    }
}
