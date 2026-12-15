package ru.igornikitin.studynotes.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Настраивает источник времени для повторения заметок. */
@Configuration(proxyBeanMethods = false)
public class ClockConfig {

    /** Возвращает системные часы с часовым поясом UTC. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
