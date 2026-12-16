package ru.igornikitin.studynotes.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.DispatcherTypeRequestMatcher;

import ru.igornikitin.studynotes.domain.user.UserRole;

/** Настройки безопасности приложения. */
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    /** Гостям доступны главная, вход и регистрация. Отчёты JavaMelody видит только администратор. */
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // При выходе из аккаунта Spring MVC завершает открытый поток уже после удаления сессии.
        var reviewStreamCompletion = new AndRequestMatcher(
                new DispatcherTypeRequestMatcher(DispatcherType.ASYNC),
                PathPatternRequestMatcher.pathPattern(HttpMethod.GET, "/notes/review/count/stream"));

        http.authorizeHttpRequests(requests -> requests
                        .requestMatchers(reviewStreamCompletion).permitAll()
                        .requestMatchers("/", "/index.html", "/registration", "/error",
                                "/home.css", "/registration.css", "/navigation.css",
                                "/password-visibility.js", "/favicon.ico").permitAll()
                        .requestMatchers("/monitoring", "/monitoring/**").hasRole(UserRole.ADMIN.name())
                        .anyRequest().authenticated())
                .formLogin(form -> form.loginPage("/login").permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout").permitAll());
        return http.build();
    }

    /** Создаёт BCrypt-кодировщик для хеширования и проверки паролей. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
