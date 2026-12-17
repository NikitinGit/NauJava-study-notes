package ru.igornikitin.studynotes.domain.tag;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import ru.igornikitin.studynotes.domain.audit.AuditedEntity;
import ru.igornikitin.studynotes.domain.note.Note;

/** Назначение личного тега заметке того же владельца. */
@Entity
@Table(name = "note_tags")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NoteTag extends AuditedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private Long ownerId;

    @Column(name = "note_id", nullable = false, updatable = false)
    private Long noteId;

    @Column(name = "tag_id", nullable = false, updatable = false)
    private Long tagId;

    /** Связывает сохранённые заметку и тег после проверки их владельца. */
    public static NoteTag assign(Note note, Tag tag) {
        if (note == null || note.getId() == null) {
            throw new IllegalArgumentException("Сначала сохраните заметку");
        }
        if (tag == null || tag.getId() == null) {
            throw new IllegalArgumentException("Сначала сохраните тег");
        }
        if (!note.getOwnerId().equals(tag.getOwnerId())) {
            throw new IllegalArgumentException("Заметка и тег должны принадлежать одному пользователю");
        }
        NoteTag noteTag = new NoteTag();
        noteTag.ownerId = note.getOwnerId();
        noteTag.noteId = note.getId();
        noteTag.tagId = tag.getId();
        return noteTag;
    }
}
