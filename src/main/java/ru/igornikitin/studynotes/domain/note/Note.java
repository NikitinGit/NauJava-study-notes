package ru.igornikitin.studynotes.domain.note;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

import ru.igornikitin.studynotes.domain.audit.AuditedEntity;

/** Личная заметка пользователя. */
@Entity
@Table(name = "notes")
@Getter
public class Note extends AuditedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private Long ownerId;

    @Column(nullable = false, columnDefinition = "text")
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    /** Конструктор для JPA. */
    protected Note() {
    }

    /** Создаёт заметку для указанного владельца. */
    public static Note create(Long ownerId, String title, String content) {
        if (ownerId == null) {
            throw new IllegalArgumentException("Укажите владельца заметки");
        }
        Note note = new Note();
        note.ownerId = ownerId;
        note.edit(title, content);
        return note;
    }

    /** Обновляет заголовок и текст. Заметку можно сохранить с пустым текстом. */
    public void edit(String title, String content) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Укажите заголовок заметки");
        }
        this.title = title;
        this.content = content == null ? "" : content;
    }
}
