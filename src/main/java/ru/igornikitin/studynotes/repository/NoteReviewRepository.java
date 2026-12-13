package ru.igornikitin.studynotes.repository;

import java.util.List;

import org.springframework.data.repository.Repository;

import ru.igornikitin.studynotes.domain.note.NoteReview;
import ru.igornikitin.studynotes.dto.note.ReviewResultDto;

/** Хранение отдельных попыток повторения заметки. */
public interface NoteReviewRepository extends Repository<NoteReview, Long> {

    /** Сохраняет ответ после проверки владельца заметки. */
    NoteReview save(NoteReview review);

    /** Возвращает ответы по времени, при совпадении времени — по порядку вставки. */
    List<ReviewResultDto> findByNoteIdOrderByAnsweredAtAscIdAsc(Long noteId);
}
