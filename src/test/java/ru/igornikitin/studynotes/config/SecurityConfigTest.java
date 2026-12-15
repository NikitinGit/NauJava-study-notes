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

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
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

    @DisplayName("Гостю доступны главная страница, форма входа и регистрация")
    @ParameterizedTest(name = "GET {0}", quoteTextArguments = false)
    @ValueSource(strings = {"/", "/login", "/registration"})
    void publicPagesAreAvailableToGuests(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isOk());
    }

    @DisplayName("Защищённые страницы перенаправляют гостя на страницу входа")
    @ParameterizedTest(name = "GET {0}", quoteTextArguments = false)
    @ValueSource(strings = {"/notes", "/notes/review", "/notes/review/statistics", "/monitoring"})
    void protectedPagesRedirectGuestsToLogin(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(unauthenticated());
    }

    @Test
    @DisplayName("После входа пользователь видит свои заметки, а выход завершает сессию")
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

    @DisplayName("При неверном пароле и неизвестном логине ошибка входа одинакова")
    @ParameterizedTest(name = "{argumentSetName}")
    @MethodSource("invalidCredentials")
    void rejectsInvalidCredentials(String login, String password) throws Exception {
        registrationService.register("student", "test-password");

        mockMvc.perform(formLogin().user(login).password(password))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    /** Названия причин отказа позволяют различать запуски без вывода паролей. */
    private static List<Arguments> invalidCredentials() {
        return List.of(
                Arguments.argumentSet("Неверный пароль", "student", "wrong-password"),
                Arguments.argumentSet("Неизвестный логин", "unknown", "test-password"));
    }

    @Test
    @DisplayName("Вход без CSRF-токена отклоняется даже при верном пароле")
    void rejectsLoginWithoutCsrfToken() throws Exception {
        registrationService.register("student", "test-password");

        mockMvc.perform(post("/login").param("username", "student").param("password", "test-password"))
                .andExpect(status().isForbidden())
                .andExpect(unauthenticated());
    }

    @Test
    @DisplayName("Обычный пользователь не видит ссылку на мониторинг и не может открыть отчёт")
    @WithMockUser(roles = "USER")
    void deniesMonitoringToRegularUser() throws Exception {
        mockMvc.perform(get("/")).andExpect(model().attribute("canViewMonitoring", false));
        mockMvc.perform(get("/monitoring")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Администратор видит ссылку на мониторинг и может открыть отчёт")
    @WithMockUser(roles = "ADMIN")
    void allowsMonitoringForAdministrator() throws Exception {
        mockMvc.perform(get("/")).andExpect(model().attribute("canViewMonitoring", true));
        mockMvc.perform(get("/monitoring")).andExpect(status().isOk());
    }
}
