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

import ru.igornikitin.studynotes.domain.audit.AuditedEntity;

/** Одна попытка повторения заметки с самооценкой владельца. */
@Entity
@Table(name = "note_reviews")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NoteReview extends AuditedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "note_id", nullable = false, updatable = false)
    private Long noteId;

    @Column(nullable = false, updatable = false)
    private boolean remembered;

    @Column(name = "answered_at", nullable = false, updatable = false)
    private Instant answeredAt;

    /** Фиксирует результат и время принятия ответа на сервере. */
    public static NoteReview record(Long noteId, boolean remembered, Instant answeredAt) {
        if (noteId == null) {
            throw new IllegalArgumentException("Укажите заметку для повторения");
        }
        NoteReview review = new NoteReview();
        review.noteId = noteId;
        review.remembered = remembered;
        review.answeredAt = Objects.requireNonNull(answeredAt, "Укажите время ответа");
        return review;
    }
}
