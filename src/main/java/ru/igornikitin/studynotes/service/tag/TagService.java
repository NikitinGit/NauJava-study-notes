package ru.igornikitin.studynotes.service.tag;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.AuditorAware;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.igornikitin.studynotes.domain.tag.Tag;
import ru.igornikitin.studynotes.dto.tag.TagDto;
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

    /** Создаёт тег или возвращает существующий тег владельца с исходным написанием названия. */
    @Transactional
    public TagDto getOrCreate(Long ownerId, String name) {
        Tag tag = Tag.create(ownerId, name);
        String actor = auditActorProvider.getCurrentAuditor()
                .orElseThrow(() -> new IllegalStateException("Не удалось определить автора тега"));

        tagRepository.insertIfAbsent(ownerId, tag.getName(), actor);
        Tag savedTag = tagRepository.findByOwnerIdAndNameIgnoreCase(ownerId, tag.getName())
                .orElseThrow(() -> new IllegalStateException("Не удалось получить тег после сохранения"));
        return new TagDto(savedTag.getId(), savedTag.getName());
    }
}
