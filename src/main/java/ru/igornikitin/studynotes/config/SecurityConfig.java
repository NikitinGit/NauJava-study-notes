package ru.igornikitin.studynotes.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Настройки безопасности приложения. */
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    /** Создаёт BCrypt-кодировщик для хеширования и проверки паролей. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
