package ru.igornikitin.studynotes.controller.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import ru.igornikitin.studynotes.config.PostgresTestConfig;
import ru.igornikitin.studynotes.domain.user.User;
import ru.igornikitin.studynotes.domain.user.UserRole;
import ru.igornikitin.studynotes.dto.auth.RegistrationForm;
import ru.igornikitin.studynotes.repository.UserRepository;

/** Проверяет регистрацию через форму и сохранение учётной записи в PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
@ActiveProfiles("test")
@Transactional
class RegistrationControllerTest {

    /** Одна буква «я» занимает два байта в UTF-8. */
    private static final String PASSWORD_AT_BYTE_LIMIT = "я".repeat(RegistrationForm.BCRYPT_MAX_PASSWORD_BYTES / 2);

    private final MockMvc mockMvc;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /** Подключает реальные компоненты регистрации и проверки паролей. */
    @Autowired
    RegistrationControllerTest(MockMvc mockMvc, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.mockMvc = mockMvc;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Test
    @DisplayName("Регистрация обрезает пробелы по краям логина, хеширует пароль и назначает роль USER")
    void registersRegularUserWithNormalizedLoginAndHashedPassword() throws Exception {
        String password = "  учебный пароль  ";
        mockMvc.perform(registration("  student  ", password).param("role", UserRole.ADMIN.name()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/registration"))
                .andExpect(flash().attribute("registered", true))
                .andExpect(unauthenticated());

        User user = userRepository.findByLogin("student").orElseThrow();
        assertThat(user.getRole()).isEqualTo(UserRole.USER);
        assertThat(user.getPasswordHash()).isNotEqualTo(password);
        assertThat(passwordEncoder.matches(password, user.getPasswordHash())).isTrue();
    }

    @Test
    @DisplayName("Повторная регистрация с занятым логином не меняет пароль владельца")
    void rejectsTakenLoginWithoutChangingPassword() throws Exception {
        mockMvc.perform(registration("student", "original-password"))
                .andExpect(redirectedUrl("/registration"));

        mockMvc.perform(registration(" student ", "replacement-password"))
                .andExpect(status().isOk())
                .andExpect(view().name("registration"))
                .andExpect(model().attributeHasFieldErrorCode("form", "login", "registration.login.taken"));

        User user = userRepository.findByLogin("student").orElseThrow();
        assertThat(passwordEncoder.matches("original-password", user.getPasswordHash())).isTrue();
    }

    @Test
    @DisplayName("Регистрация отклоняет логин и пароль из одних пробелов")
    void rejectsBlankLoginAndPassword() throws Exception {
        mockMvc.perform(registration("   ", "   "))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "login", "password"));

        assertThat(userRepository.count()).isZero();
    }

    @Test
    @DisplayName("Регистрация принимает пароль предельной длины в байтах для BCrypt")
    void acceptsPasswordAtBcryptByteLimit() throws Exception {
        mockMvc.perform(registration("student", PASSWORD_AT_BYTE_LIMIT))
                .andExpect(redirectedUrl("/registration"));

        User user = userRepository.findByLogin("student").orElseThrow();
        assertThat(passwordEncoder.matches(PASSWORD_AT_BYTE_LIMIT, user.getPasswordHash())).isTrue();
    }

    @Test
    @DisplayName("Регистрация отклоняет пароль, который превышает лимит BCrypt на один байт")
    void rejectsPasswordExceedingBcryptByteLimit() throws Exception {
        mockMvc.perform(registration("student", PASSWORD_AT_BYTE_LIMIT + "a"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("form", "password", "registration.password.tooLong"));

        assertThat(userRepository.findByLogin("student")).isEmpty();
    }

    @Test
    @DisplayName("Без CSRF-токена регистрация отклоняется")
    void rejectsRegistrationWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/registration").param("login", "student").param("password", "test-password"))
                .andExpect(status().isForbidden());

        assertThat(userRepository.findByLogin("student")).isEmpty();
    }

    /** Создаёт запрос с полями формы и действительным CSRF-токеном. */
    private MockHttpServletRequestBuilder registration(String login, String password) {
        return post("/registration").with(csrf()).param("login", login).param("password", password);
    }
}
