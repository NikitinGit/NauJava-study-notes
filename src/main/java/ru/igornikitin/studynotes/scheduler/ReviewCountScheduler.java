package ru.igornikitin.studynotes.scheduler;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import ru.igornikitin.studynotes.controller.note.ReviewCountSubscriptions;

/** Распределяет обновления счётчиков разных пользователей между потоками рассылки. */
@Slf4j
@Component
public class ReviewCountScheduler {

    private final ReviewCountSubscriptions reviewCountSubscriptions;
    private final ThreadPoolTaskExecutor reviewCountExecutor;
    private CompletableFuture<Void> currentRefresh = CompletableFuture.completedFuture(null);

    /**
     * Для пула рассылки {@code reviewCountExecutor} задано {@code defaultCandidate = false}.
     * Без {@code @Qualifier} Spring внедрит общий пул {@code applicationTaskExecutor},
     * и ограничение числа потоков для рассылки не сработает.
     */
    public ReviewCountScheduler(ReviewCountSubscriptions reviewCountSubscriptions,
                                @Qualifier("reviewCountExecutor") ThreadPoolTaskExecutor reviewCountExecutor) {
        this.reviewCountSubscriptions = reviewCountSubscriptions;
        this.reviewCountExecutor = reviewCountExecutor;
    }

    /** Передаёт подсчёт и отправку в пул. Пропускает запуск, пока идёт предыдущая рассылка. */
    @Scheduled(cron = "${study-notes.review-count.cron}")
    public void refreshReviewCounts() {
        if (!currentRefresh.isDone() || !reviewCountSubscriptions.hasSubscribers()) {
            return;
        }

        currentRefresh = reviewCountExecutor.submitCompletable(reviewCountSubscriptions::createRefreshTasks)
                .thenCompose(this::sendCounts)
                .exceptionally(exception -> {
                    log.warn("Не удалось выполнить рассылку счётчиков повторений", exception);
                    return null;
                });
    }

    /** Распределяет отправку готовых счётчиков между потоками и отслеживает завершение всей рассылки. */
    private CompletableFuture<Void> sendCounts(List<Runnable> tasks) {
        if (tasks.isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }

        // Потоки разбирают очередь пользователей одной рассылки. Число задач в пуле ограничено числом потоков.
        var pending = new ArrayBlockingQueue<Runnable>(tasks.size());
        pending.addAll(tasks);
        int workerCount = Math.min(tasks.size(), reviewCountExecutor.getMaxPoolSize());
        var workers = new CompletableFuture<?>[workerCount];
        for (int i = 0; i < workerCount; i++) {
            workers[i] = reviewCountExecutor.submitCompletable(() -> sendPendingCounts(pending));
        }
        return CompletableFuture.allOf(workers);
    }

    /** Освободившийся поток берёт следующего пользователя, пока не закончатся задачи этой рассылки. */
    private void sendPendingCounts(Queue<Runnable> pending) {
        Runnable task;
        while ((task = pending.poll()) != null) {
            try {
                task.run();
            } catch (RuntimeException exception) {
                log.warn("Не удалось обновить счётчик повторений", exception);
            }
        }
    }
}
