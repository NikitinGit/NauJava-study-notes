package ru.igornikitin.studynotes.domain.note;

import java.time.Instant;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;

import ru.igornikitin.studynotes.domain.audit.AuditedEntity;

/** Личная заметка. Динамическое обновление защищает срок повторения при параллельной правке текста. */
@Entity
@Table(name = "notes")
@DynamicUpdate
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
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

    @Column(name = "next_review_at")
    private Instant nextReviewAt;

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

    /** Разрешает ответ, если срок повторения не назначен или наступил к указанному моменту. */
    public boolean isDueForReview(Instant now) {
        Objects.requireNonNull(now, "Укажите время проверки");
        return nextReviewAt == null || !nextReviewAt.isAfter(now);
    }

    /** Назначает срок следующего повторения после ответа владельца. */
    public void scheduleNextReview(Instant nextReviewAt) {
        this.nextReviewAt = Objects.requireNonNull(nextReviewAt, "Укажите время следующего повторения");
    }
}
