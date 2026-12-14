package ru.igornikitin.studynotes.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import ru.igornikitin.studynotes.domain.note.NoteReview;
import ru.igornikitin.studynotes.dto.note.ReviewResultDto;
import ru.igornikitin.studynotes.dto.note.ReviewStatisticsDto;

/** Хранение отдельных попыток повторения заметки. */
public interface NoteReviewRepository extends Repository<NoteReview, Long> {

    /** Сохраняет ответ после проверки владельца заметки. */
    NoteReview save(NoteReview review);

    /** Возвращает ответы по времени, при совпадении времени — по порядку вставки. */
    List<ReviewResultDto> findByNoteIdOrderByAnsweredAtAscIdAsc(Long noteId);

    /** Считает все ответы и ответы «Вспомнил» только по заметкам указанного владельца. */
    @Query("""
            SELECT NEW ru.igornikitin.studynotes.dto.note.ReviewStatisticsDto(
                COUNT(review.id),
                COUNT(review.id) FILTER (WHERE review.remembered = TRUE)
            )
            FROM NoteReview review
            JOIN Note note ON note.id = review.noteId
            WHERE note.ownerId = :ownerId
            """)
    ReviewStatisticsDto findStatisticsByOwnerId(@Param("ownerId") Long ownerId);
}
