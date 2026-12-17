package ru.igornikitin.studynotes.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.DispatcherTypeRequestMatcher;

import ru.igornikitin.studynotes.domain.user.UserRole;

/** Настройки безопасности приложения. */
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    /** API использует сессию сайта и CSRF. Гостю возвращаем 401 без перенаправления на форму входа. */
    @Bean
    @Order(1)
    SecurityFilterChain apiSecurityFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/**")
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.GET, "/api/csrf").permitAll()
                        .anyRequest().authenticated())
                .requestCache(cache -> cache.disable())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
        return http.build();
    }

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
                                "/home.css", "/home-examples.js", "/home-icons.svg", "/study-notes.svg",
                                "/error.css", "/auth.css", "/navigation.css", "/study-cards.svg",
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
