package ru.igornikitin.studynotes.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import ru.igornikitin.studynotes.domain.note.NoteReview;
import ru.igornikitin.studynotes.dto.note.ReviewHistoryItemDto;
import ru.igornikitin.studynotes.dto.note.ReviewResultDto;
import ru.igornikitin.studynotes.dto.note.ReviewStatisticsDto;

/** Хранение отдельных попыток повторения заметки. */
public interface NoteReviewRepository extends Repository<NoteReview, Long> {

    /** Сохраняет ответ после проверки владельца заметки. */
    NoteReview save(NoteReview review);

    /** Сортирует ответы по времени. При равном времени первым идёт ответ с меньшим ID. */
    List<ReviewResultDto> findByNoteIdOrderByAnsweredAtAscIdAsc(Long noteId);

    /** Сначала возвращает новые попытки владельца. При совпадении времени порядок задаёт ID попытки. */
    @Query("""
            SELECT NEW ru.igornikitin.studynotes.dto.note.ReviewHistoryItemDto(
                note.id, note.title, review.answeredAt, review.remembered
            )
            FROM NoteReview review
            JOIN Note note ON note.id = review.noteId
            WHERE note.ownerId = :ownerId
            ORDER BY review.answeredAt DESC, review.id DESC
            """)
    List<ReviewHistoryItemDto> findHistoryByOwnerId(@Param("ownerId") Long ownerId, Pageable pageable);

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
