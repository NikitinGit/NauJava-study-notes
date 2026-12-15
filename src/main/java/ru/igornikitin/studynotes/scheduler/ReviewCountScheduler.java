package ru.igornikitin.studynotes.scheduler;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import ru.igornikitin.studynotes.controller.note.ReviewCountSubscriptions;

/** Планировщик обновления счётчиков доступных повторений. */
@Component
@RequiredArgsConstructor
public class ReviewCountScheduler {

    private final ReviewCountSubscriptions reviewCountSubscriptions;

    /** Запускает рассылку счётчиков пользователям с активными SSE-подписками. */
    @Scheduled(cron = "${study-notes.review-count.cron}")
    public void refreshReviewCounts() {
        reviewCountSubscriptions.refreshReviewCounts();
    }
}
