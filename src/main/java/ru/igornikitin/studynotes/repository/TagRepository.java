package ru.igornikitin.studynotes.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import ru.igornikitin.studynotes.domain.tag.Tag;
import ru.igornikitin.studynotes.dto.tag.TagDto;

/** Хранение и поиск личных тегов пользователя. */
public interface TagRepository extends Repository<Tag, Long> {

    /** При одновременном создании одного тега сохраняет название и аудит первой записи. */
    @Modifying
    @NativeQuery("""
            INSERT INTO tags (owner_id, name, created_by, created_at, modified_by, modified_at)
            VALUES (:ownerId, :name, :actor, CURRENT_TIMESTAMP, :actor, CURRENT_TIMESTAMP)
            ON CONFLICT (owner_id, LOWER(BTRIM(name))) DO NOTHING
            """)
    void insertIfAbsent(@Param("ownerId") Long ownerId, @Param("name") String name, @Param("actor") String actor);

    /** Сравнивает названия по тем же правилам, что и уникальный индекс в таблице tags. */
    @Query("""
            SELECT tag
            FROM Tag tag
            WHERE tag.ownerId = :ownerId
              AND LOWER(TRIM(tag.name)) = LOWER(TRIM(:name))
            """)
    Optional<Tag> findByOwnerIdAndNameIgnoreCase(@Param("ownerId") Long ownerId, @Param("name") String name);

    /** Загружает выбранные теги владельца одним запросом для назначения заметке. */
    List<Tag> findAllByOwnerIdAndIdIn(Long ownerId, Collection<Long> tagIds);

    /** Считает выбранные теги владельца без загрузки их названий. */
    long countByOwnerIdAndIdIn(Long ownerId, Collection<Long> tagIds);

    /** Возвращает теги владельца в алфавитном порядке. */
    List<TagDto> findAllByOwnerIdOrderByNameAsc(Long ownerId);
}
