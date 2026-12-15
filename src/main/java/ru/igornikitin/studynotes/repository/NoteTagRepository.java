package ru.igornikitin.studynotes.repository;

import java.util.Collection;
import java.util.Set;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import ru.igornikitin.studynotes.domain.tag.NoteTag;

/** Хранение связей между заметками и тегами одного владельца. */
public interface NoteTagRepository extends Repository<NoteTag, Long> {

    /** Сохраняет назначение тега заметке. */
    NoteTag save(NoteTag noteTag);

    /** Возвращает идентификаторы тегов, уже назначенных заметке владельца. */
    @Query("""
            SELECT noteTag.tagId
            FROM NoteTag noteTag
            WHERE noteTag.ownerId = :ownerId AND noteTag.noteId = :noteId
            """)
    Set<Long> findTagIdsByOwnerIdAndNoteId(@Param("ownerId") Long ownerId, @Param("noteId") Long noteId);

    /** Снимает выбранные теги с заметки владельца, сохраняя сами теги. */
    @Transactional
    @Modifying
    @Query("""
            DELETE FROM NoteTag noteTag
            WHERE noteTag.ownerId = :ownerId
              AND noteTag.noteId = :noteId
              AND noteTag.tagId IN :tagIds
            """)
    void removeTagsFromNote(@Param("ownerId") Long ownerId, @Param("noteId") Long noteId,
                            @Param("tagIds") Collection<Long> tagIds);
}
