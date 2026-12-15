package ru.igornikitin.studynotes.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import ru.igornikitin.studynotes.service.auth.RegistrationService;

/** Проверяет вход через Spring Security, завершение сессии и доступ к защищённым страницам. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
@ActiveProfiles("test")
@Transactional
class SecurityConfigTest {

    private final MockMvc mockMvc;
    private final RegistrationService registrationService;

    /** Подключает цепочку фильтров приложения и регистрацию тестового пользователя. */
    @Autowired
    SecurityConfigTest(MockMvc mockMvc, RegistrationService registrationService) {
        this.mockMvc = mockMvc;
        this.registrationService = registrationService;
    }

    /** Гость может открыть главную страницу и обе формы. */
    @ParameterizedTest
    @ValueSource(strings = {"/", "/login", "/registration"})
    void publicPagesAreAvailableToGuests(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isOk());
    }

    /** Для доступа к личным данным и отчётам требуется вход. */
    @ParameterizedTest
    @ValueSource(strings = {"/notes", "/notes/review", "/notes/review/statistics", "/monitoring"})
    void protectedPagesRedirectGuestsToLogin(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(unauthenticated());
    }

    /** После входа пользователь открывает свои заметки, а выход завершает ту же сессию. */
    @Test
    void logsInWithRegisteredAccountAndInvalidatesSessionOnLogout() throws Exception {
        registrationService.register("student", "test-password");

        MvcResult loginResult = mockMvc.perform(formLogin().user(" student ").password("test-password"))
                .andExpect(authenticated().withUsername("student").withRoles("USER"))
                .andExpect(redirectedUrl("/"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mockMvc.perform(get("/notes").session(session))
                .andExpect(status().isOk())
                .andExpect(authenticated().withUsername("student"));

        mockMvc.perform(post("/logout").session(session).with(csrf()))
                .andExpect(redirectedUrl("/login?logout"))
                .andExpect(unauthenticated());
        assertThat(session.isInvalid()).isTrue();
    }

    /** Неверный пароль и неизвестный логин приводят к одной и той же ошибке входа. */
    @ParameterizedTest
    @CsvSource({"student, wrong-password", "unknown, test-password"})
    void rejectsInvalidCredentials(String login, String password) throws Exception {
        registrationService.register("student", "test-password");

        mockMvc.perform(formLogin().user(login).password(password))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    /** Без CSRF-токена вход отклоняется даже при верном пароле. */
    @Test
    void rejectsLoginWithoutCsrfToken() throws Exception {
        registrationService.register("student", "test-password");

        mockMvc.perform(post("/login").param("username", "student").param("password", "test-password"))
                .andExpect(status().isForbidden())
                .andExpect(unauthenticated());
    }

    /** Обычный пользователь не видит ссылку на мониторинг и не может открыть отчёт напрямую. */
    @Test
    @WithMockUser(roles = "USER")
    void deniesMonitoringToRegularUser() throws Exception {
        mockMvc.perform(get("/")).andExpect(model().attribute("canViewMonitoring", false));
        mockMvc.perform(get("/monitoring")).andExpect(status().isForbidden());
    }

    /** Администратору доступна ссылка на главной странице и сам отчёт JavaMelody. */
    @Test
    @WithMockUser(roles = "ADMIN")
    void allowsMonitoringForAdministrator() throws Exception {
        mockMvc.perform(get("/")).andExpect(model().attribute("canViewMonitoring", true));
        mockMvc.perform(get("/monitoring")).andExpect(status().isOk());
    }
}
