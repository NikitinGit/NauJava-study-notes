package ru.igornikitin.studynotes.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** Выделяет для рассылки счётчиков отдельный пул, сохраняя стандартный исполнитель Spring MVC. */
@Configuration(proxyBeanMethods = false)
public class ReviewCountExecutorConfig {

    /**
     * Создаёт пул для рассылки счётчиков. Благодаря {@code defaultCandidate = false}
     * Spring Boot сохраняет стандартный {@code applicationTaskExecutor}, а планировщик
     * выбирает этот пул через {@code @Qualifier("reviewCountExecutor")}.
     *
     * <p>После общего запроса к БД планировщик создаёт не больше одной задачи отправки на поток.
     * Каждая задача берёт пользователей из общей очереди {@code pending}, поэтому
     * вместимость очереди пула не ограничивает число получателей.
     */
    @Bean(defaultCandidate = false)
    ThreadPoolTaskExecutor reviewCountExecutor(@Value("${study-notes.review-count.pool-size}") int poolSize) {
        var executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(poolSize);
        executor.setMaxPoolSize(poolSize);
        executor.setQueueCapacity(poolSize);
        executor.setThreadNamePrefix("review-count-");
        return executor;
    }
}
