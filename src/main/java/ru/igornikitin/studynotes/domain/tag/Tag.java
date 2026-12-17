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

/** Личный тег для группировки заметок одного пользователя. */
@Entity
@Table(name = "tags")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Tag extends AuditedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private Long ownerId;

    @Column(nullable = false, columnDefinition = "text")
    private String name;

    /** Убирает пробелы по краям названия и сохраняет выбранный пользователем регистр. */
    public static Tag create(Long ownerId, String name) {
        if (ownerId == null) {
            throw new IllegalArgumentException("Укажите владельца тега");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Укажите название тега");
        }
        Tag tag = new Tag();
        tag.ownerId = ownerId;
        tag.name = name.strip();
        return tag;
    }
}
