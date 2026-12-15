package ru.igornikitin.studynotes.controller.note;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import ru.igornikitin.studynotes.config.PostgresTestConfig;
import ru.igornikitin.studynotes.domain.note.Note;
import ru.igornikitin.studynotes.service.auth.RegistrationService;
import ru.igornikitin.studynotes.service.auth.StudyNotesUserDetails;

/** Проверяет работу с личными заметками через формы и изоляцию данных двух пользователей. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
@ActiveProfiles("test")
@Transactional
class NoteControllerTest {

    /** Адрес формы редактирования и сохранения правок. */
    private static final String EDIT_NOTE = "/notes/{noteId}/edit";

    /** Адрес подтверждения и выполнения удаления. */
    private static final String DELETE_NOTE = "/notes/{noteId}/delete";

    private final MockMvc mockMvc;
    private final RegistrationService registrationService;
    private final UserDetailsService userDetailsService;
    private final EntityManager entityManager;

    private StudyNotesUserDetails owner;
    private StudyNotesUserDetails otherUser;

    /** Подключает MVC, учётные записи приложения и доступ к тестовой БД. */
    @Autowired
    NoteControllerTest(MockMvc mockMvc, RegistrationService registrationService,
                       UserDetailsService userDetailsService, EntityManager entityManager) {
        this.mockMvc = mockMvc;
        this.registrationService = registrationService;
        this.userDetailsService = userDetailsService;
        this.entityManager = entityManager;
    }

    /** Оба пользователя имеют одну роль и разные идентификаторы в PostgreSQL. */
    @BeforeEach
    void registerUsers() {
        owner = registerUser("owner");
        otherUser = registerUser("other-user");
    }

    @Test
    @DisplayName("Заметка принадлежит вошедшему пользователю даже при подмене ID владельца")
    void createsNoteForAuthenticatedUserDespiteSubmittedOwnerId() throws Exception {
        mockMvc.perform(get("/notes/new").with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(view().name("notes/note-form"))
                .andExpect(model().attributeExists("form"));

        mockMvc.perform(post("/notes").with(user(owner)).with(csrf())
                        .param("title", "Итератор")
                        .param("content", "Последовательный обход коллекции")
                        .param("ownerId", otherUser.getUserId().toString()))
                .andExpect(redirectedUrl("/notes"))
                .andExpect(flash().attribute("noteCreated", true));

        assertThat(storedNotes()).singleElement().satisfies(note -> {
            assertThat(note.getOwnerId()).isEqualTo(owner.getUserId());
            assertThat(note.getTitle()).isEqualTo("Итератор");
            assertThat(note.getContent()).isEqualTo("Последовательный обход коллекции");
        });
    }

    @Test
    @DisplayName("Заметку можно создать с одним заголовком")
    void acceptsTitleWithoutContent() throws Exception {
        mockMvc.perform(post("/notes").with(user(owner)).with(csrf()).param("title", "Черновик"))
                .andExpect(redirectedUrl("/notes"));

        assertThat(storedNotes()).singleElement().satisfies(note -> {
            assertThat(note.getTitle()).isEqualTo("Черновик");
            assertThat(note.getContent()).isEmpty();
        });
    }

    @Test
    @DisplayName("Заметка с заголовком из одних пробелов не создаётся")
    void rejectsCreationWithBlankTitle() throws Exception {
        mockMvc.perform(post("/notes").with(user(owner)).with(csrf()).param("title", "   "))
                .andExpect(status().isOk())
                .andExpect(view().name("notes/note-form"))
                .andExpect(model().attributeHasFieldErrors("form", "title"));

        assertThat(storedNotes()).isEmpty();
    }

    @DisplayName("Пользователь видит только свои заметки")
    @ParameterizedTest(name = "GET {0}", quoteTextArguments = false)
    @ValueSource(strings = {"/notes", "/notes/review", "/notes/review/due"})
    void showsOnlyCurrentUsersNotes(String path) throws Exception {
        saveNote(owner, "Мой вопрос", "Мой ответ");
        saveNote(otherUser, "Чужой вопрос", "Чужой ответ");

        mockMvc.perform(get(path).with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Мой вопрос")))
                .andExpect(content().string(containsString("Мой ответ")))
                .andExpect(content().string(not(containsString("Чужой вопрос"))))
                .andExpect(content().string(not(containsString("Чужой ответ"))));
    }

    @Test
    @DisplayName("Владелец может открыть заметку и изменить её заголовок и текст")
    void ownerCanOpenAndUpdateNote() throws Exception {
        Long noteId = saveNote(owner, "Черновик", "Первый вариант");

        mockMvc.perform(get(EDIT_NOTE, noteId).with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("noteId", noteId))
                .andExpect(content().string(containsString("Черновик")))
                .andExpect(content().string(containsString("Первый вариант")));

        mockMvc.perform(post(EDIT_NOTE, noteId).with(user(owner)).with(csrf())
                        .param("title", "Коллекции").param("content", "Второй вариант"))
                .andExpect(redirectedUrl("/notes"))
                .andExpect(flash().attribute("noteUpdated", true));

        assertOnlyStoredNote(noteId, "Коллекции", "Второй вариант");
    }

    @Test
    @DisplayName("При заголовке из одних пробелов форма показывает ошибку, а текст заметки не меняется")
    void rejectsUpdateWithBlankTitle() throws Exception {
        Long noteId = saveNote(owner, "Коллекции", "Исходный текст");

        mockMvc.perform(post(EDIT_NOTE, noteId).with(user(owner)).with(csrf())
                        .param("title", "   ").param("content", "Новый текст"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("noteId", noteId))
                .andExpect(model().attributeHasFieldErrors("form", "title"));

        assertOnlyStoredNote(noteId, "Коллекции", "Исходный текст");
    }

    @Test
    @DisplayName("После подтверждения удаляется только выбранная заметка")
    void ownerCanDeleteOnlyTheConfirmedNote() throws Exception {
        Long noteId = saveNote(owner, "Черновик", "Текст черновика");
        Long keptNoteId = saveNote(owner, "Конспект", "Важный текст");

        mockMvc.perform(get(DELETE_NOTE, noteId).with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("noteId", noteId))
                .andExpect(model().attribute("noteTitle", "Черновик"));
        assertThat(storedNotes()).extracting(Note::getId).containsExactlyInAnyOrder(noteId, keptNoteId);

        mockMvc.perform(post(DELETE_NOTE, noteId).with(user(owner)).with(csrf()))
                .andExpect(redirectedUrl("/notes"))
                .andExpect(flash().attribute("noteDeleted", true));

        assertOnlyStoredNote(keptNoteId, "Конспект", "Важный текст");
        mockMvc.perform(get(EDIT_NOTE, noteId).with(user(owner))).andExpect(status().isNotFound());
    }

    @DisplayName("Запрос формы для чужой заметки возвращает 404 и не раскрывает её содержимое")
    @ParameterizedTest(name = "GET {0}", quoteTextArguments = false)
    @ValueSource(strings = {EDIT_NOTE, DELETE_NOTE})
    void hidesOtherUsersNoteInEditAndDeleteForms(String path) throws Exception {
        Long noteId = saveNote(owner, "Личный вопрос", "Личный ответ");

        mockMvc.perform(get(path, noteId).with(user(otherUser)))
                .andExpect(status().isNotFound())
                .andExpect(content().string(not(containsString("Личный вопрос"))))
                .andExpect(content().string(not(containsString("Личный ответ"))));
    }

    @DisplayName("Попытка изменить чужую заметку возвращает 404 даже при подмене ID владельца")
    @ParameterizedTest(name = "{argumentSetName}")
    @MethodSource("titlesForUnauthorizedEdit")
    void rejectsEditingAnotherUsersNote(String title) throws Exception {
        Long noteId = saveNote(owner, "Личный вопрос", "Личный ответ");

        mockMvc.perform(post(EDIT_NOTE, noteId).with(user(otherUser)).with(csrf())
                        .param("ownerId", owner.getUserId().toString())
                        .param("title", title).param("content", "Подмена текста"))
                .andExpect(status().isNotFound());

        assertOnlyStoredNote(noteId, "Личный вопрос", "Личный ответ");
    }

    /** Эти заголовки проверяют доступ при успешной валидации формы и при ошибке ввода. */
    private static List<Arguments> titlesForUnauthorizedEdit() {
        return List.of(
                Arguments.argumentSet("Заполненный заголовок", "Подмена заголовка"),
                Arguments.argumentSet("Заголовок из одних пробелов", "   "));
    }

    @Test
    @DisplayName("Попытка удалить чужую заметку возвращает 404, заметка остаётся у владельца")
    void rejectsDeletingAnotherUsersNote() throws Exception {
        Long noteId = saveNote(owner, "Личный вопрос", "Личный ответ");

        mockMvc.perform(post(DELETE_NOTE, noteId).with(user(otherUser)).with(csrf())
                        .param("ownerId", owner.getUserId().toString()))
                .andExpect(status().isNotFound());

        assertOnlyStoredNote(noteId, "Личный вопрос", "Личный ответ");
    }

    /** Загружает данные зарегистрированного пользователя с идентификатором для Spring Security. */
    private StudyNotesUserDetails registerUser(String login) {
        registrationService.register(login, "test-password");
        return (StudyNotesUserDetails) userDetailsService.loadUserByUsername(login);
    }

    /** Создаёт исходную заметку для проверки чтения, изменения или удаления. */
    private Long saveNote(StudyNotesUserDetails author, String title, String content) {
        Note note = Note.create(author.getUserId(), title, content);
        entityManager.persist(note);
        return note.getId();
    }

    /** Отправляет изменения в PostgreSQL и перечитывает записи без кеша JPA. */
    private List<Note> storedNotes() {
        entityManager.flush();
        entityManager.clear();
        return entityManager.createQuery("SELECT note FROM Note note", Note.class).getResultList();
    }

    /** Проверяет, что осталась одна запись с тем же идентификатором и владельцем. */
    private void assertOnlyStoredNote(Long noteId, String title, String content) {
        assertThat(storedNotes()).singleElement().satisfies(note -> {
            assertThat(note.getId()).isEqualTo(noteId);
            assertThat(note.getOwnerId()).isEqualTo(owner.getUserId());
            assertThat(note.getTitle()).isEqualTo(title);
            assertThat(note.getContent()).isEqualTo(content);
        });
    }
}
