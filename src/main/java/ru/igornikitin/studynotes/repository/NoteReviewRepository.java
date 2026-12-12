package ru.igornikitin.studynotes.repository;

import org.springframework.data.repository.Repository;

import ru.igornikitin.studynotes.domain.note.NoteReview;

/** Хранение отдельных попыток повторения заметки. */
public interface NoteReviewRepository extends Repository<NoteReview, Long> {

    /** Добавляет попытку в историю. */
    NoteReview save(NoteReview review);
}
