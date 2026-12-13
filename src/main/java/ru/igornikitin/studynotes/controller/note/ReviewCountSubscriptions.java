package ru.igornikitin.studynotes.controller.note;

import java.io.IOException;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionIdListener;
import jakarta.servlet.http.HttpSessionListener;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Хранит отдельное SSE-подключение для каждой открытой вкладки пользователя. */
@Component
public class ReviewCountSubscriptions implements HttpSessionListener, HttpSessionIdListener {

    /** Имя события с числом доступных повторений. */
    private static final String REVIEW_COUNT_EVENT = "review-count";

    /** Ограничивает время жизни потока, если сервер не заметил отключение браузера. */
    private static final Duration STREAM_TIMEOUT = Duration.ofMinutes(15);

    private final Set<Subscription> subscriptions = ConcurrentHashMap.newKeySet();

    /** Подписывает вкладку на счётчик владельца и отправляет его текущее значение, включая ноль. */
    public SseEmitter subscribe(Long ownerId, String sessionId, long initialCount) throws IOException {
        SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT.toMillis());
        Subscription subscription = new Subscription(ownerId, sessionId, emitter);
        emitter.onCompletion(() -> subscriptions.remove(subscription));
        emitter.onError(error -> subscriptions.remove(subscription));
        emitter.onTimeout(emitter::complete);

        emitter.send(SseEmitter.event().name(REVIEW_COUNT_EVENT).data(initialCount));
        subscriptions.add(subscription);
        return emitter;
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
    private void closeSessionStreams(String sessionId) {
        for (Subscription subscription : subscriptions) {
            if (subscription.sessionId().equals(sessionId) && subscriptions.remove(subscription)) {
                subscription.emitter().complete();
            }
        }
    }

    /** Владелец счётчика, его сессия и поток одной вкладки. */
    private record Subscription(Long ownerId, String sessionId, SseEmitter emitter) {
    }
}
