package ru.igornikitin.studynotes.controller.note;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionIdListener;
import jakarta.servlet.http.HttpSessionListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import ru.igornikitin.studynotes.service.note.NoteReviewService;

/** Отправляет число доступных повторений во все подключённые вкладки владельца заметок. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReviewCountSubscriptions implements HttpSessionListener, HttpSessionIdListener {

    /** Имя события с числом доступных повторений. */
    private static final String REVIEW_COUNT_EVENT = "review-count";

    /** Сигнал браузеру прекратить переподключения при завершении сессии. */
    private static final String SESSION_ENDED_EVENT = "session-ended";

    /** Ограничивает время жизни потока, если сервер не заметил отключение браузера. */
    private static final Duration STREAM_TIMEOUT = Duration.ofMinutes(15);

    private final NoteReviewService noteReviewService;
    private final Set<Subscription> subscriptions = ConcurrentHashMap.newKeySet();

    /** Подписывает вкладку на счётчик владельца и отправляет его текущее значение, включая ноль. */
    public SseEmitter subscribe(Long ownerId, String sessionId) throws IOException {
        long initialCount = noteReviewService.countNotesDueForReview(ownerId);
        SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT.toMillis());
        Subscription subscription = new Subscription(ownerId, sessionId, emitter);
        emitter.onCompletion(() -> subscriptions.remove(subscription));
        emitter.onError(error -> subscriptions.remove(subscription));
        emitter.onTimeout(emitter::complete);

        subscription.sendCount(initialCount);
        subscriptions.add(subscription);
        return emitter;
    }

    /** По расписанию запрашивает счётчик один раз для каждого подключённого пользователя. */
    @Scheduled(cron = "${study-notes.review-count.cron}")
    public void refreshReviewCounts() {
        subscriptions.stream()
                .collect(Collectors.groupingBy(Subscription::ownerId))
                .forEach(this::sendOwnerCount);
    }

    /** При ошибке чтения пропускает владельца до следующего запуска и продолжает рассылку. */
    private void sendOwnerCount(Long ownerId, List<Subscription> ownerSubscriptions) {
        long count;
        try {
            count = noteReviewService.countNotesDueForReview(ownerId);
        } catch (RuntimeException exception) {
            log.warn("Не удалось получить число доступных повторений для пользователя {}", ownerId, exception);
            return;
        }

        for (Subscription subscription : ownerSubscriptions) {
            try {
                subscription.sendCount(count);
            } catch (IOException | IllegalStateException exception) {
                subscriptions.remove(subscription);
                log.debug("Не удалось отправить счётчик повторений пользователю {}", ownerId, exception);
            }
        }
    }

    /** Закрывает подписки при выходе из аккаунта или истечении сессии. */
    @Override
    public void sessionDestroyed(HttpSessionEvent event) {
        closeSessionStreams(event.getSession().getId());
    }

    /** При повторном входе закрывает потоки, открытые под прежним идентификатором сессии. */
    @Override
    public void sessionIdChanged(HttpSessionEvent event, String oldSessionId) {
        closeSessionStreams(oldSessionId);
    }

    /** Закрывает потоки всех вкладок указанной сессии, сохраняя подключения с других устройств. */
    void closeSessionStreams(String sessionId) {
        for (Subscription subscription : subscriptions) {
            if (subscription.sessionId().equals(sessionId) && subscriptions.remove(subscription)) {
                subscription.closeForSessionEnd();
            }
        }
    }

    /** Владелец счётчика, его сессия и поток одной вкладки. */
    private record Subscription(Long ownerId, String sessionId, SseEmitter emitter) {

        /** Отправляет текущее число повторений в одну вкладку. */
        private void sendCount(long count) throws IOException {
            emitter.send(SseEmitter.event().name(REVIEW_COUNT_EVENT).data(count));
        }

        /** Отличает завершение сессии от временного обрыва связи для открытой вкладки. */
        private void closeForSessionEnd() {
            try {
                emitter.send(SseEmitter.event().name(SESSION_ENDED_EVENT).data(""));
                emitter.complete();
            } catch (IOException | IllegalStateException exception) {
                log.debug("Не удалось сообщить о завершении сессии пользователя {}", ownerId, exception);
            }
        }
    }
}
