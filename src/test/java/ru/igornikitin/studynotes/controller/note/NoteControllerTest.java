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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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

    /** Идентификатор из запроса не позволяет создать заметку от чужого имени. */
    @Test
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

    /** Для создания заметки достаточно одного заголовка. */
    @Test
    void acceptsTitleWithoutContent() throws Exception {
        mockMvc.perform(post("/notes").with(user(owner)).with(csrf()).param("title", "Черновик"))
                .andExpect(redirectedUrl("/notes"));

        assertThat(storedNotes()).singleElement().satisfies(note -> {
            assertThat(note.getTitle()).isEqualTo("Черновик");
            assertThat(note.getContent()).isEmpty();
        });
    }

    /** Пробельный заголовок возвращает форму с ошибкой без создания заметки. */
    @Test
    void rejectsCreationWithBlankTitle() throws Exception {
        mockMvc.perform(post("/notes").with(user(owner)).with(csrf()).param("title", "   "))
                .andExpect(status().isOk())
                .andExpect(view().name("notes/note-form"))
                .andExpect(model().attributeHasFieldErrors("form", "title"));

        assertThat(storedNotes()).isEmpty();
    }

    /** В списке, в режиме карточек и в очереди повторений пользователь видит только свои заметки. */
    @ParameterizedTest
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

    /** Форма открывает существующую заметку, сохранение меняет её текст и заголовок. */
    @Test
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

    /** При ошибке заголовка форма остаётся в режиме редактирования, прежний текст сохраняется. */
    @Test
    void rejectsUpdateWithBlankTitle() throws Exception {
        Long noteId = saveNote(owner, "Коллекции", "Исходный текст");

        mockMvc.perform(post(EDIT_NOTE, noteId).with(user(owner)).with(csrf())
                        .param("title", "   ").param("content", "Новый текст"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("noteId", noteId))
                .andExpect(model().attributeHasFieldErrors("form", "title"));

        assertOnlyStoredNote(noteId, "Коллекции", "Исходный текст");
    }

    /** Открытие подтверждения сохраняет запись, и только POST удаляет выбранную заметку. */
    @Test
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

    /** Прямой переход к чужим формам не раскрывает ни заголовок, ни текст. */
    @ParameterizedTest
    @ValueSource(strings = {EDIT_NOTE, DELETE_NOTE})
    void hidesOtherUsersNoteInEditAndDeleteForms(String path) throws Exception {
        Long noteId = saveNote(owner, "Личный вопрос", "Личный ответ");

        mockMvc.perform(get(path, noteId).with(user(otherUser)))
                .andExpect(status().isNotFound())
                .andExpect(content().string(not(containsString("Личный вопрос"))))
                .andExpect(content().string(not(containsString("Личный ответ"))));
    }

    /** Чужую заметку нельзя изменить, даже передав ID владельца. Ошибка заголовка также приводит к 404. */
    @ParameterizedTest
    @ValueSource(strings = {"Подмена заголовка", "   "})
    void rejectsEditingAnotherUsersNote(String title) throws Exception {
        Long noteId = saveNote(owner, "Личный вопрос", "Личный ответ");

        mockMvc.perform(post(EDIT_NOTE, noteId).with(user(otherUser)).with(csrf())
                        .param("ownerId", owner.getUserId().toString())
                        .param("title", title).param("content", "Подмена текста"))
                .andExpect(status().isNotFound());

        assertOnlyStoredNote(noteId, "Личный вопрос", "Личный ответ");
    }

    /** Прямая отправка формы удаления чужой заметки оставляет запись у владельца. */
    @Test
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
