package ru.igornikitin.studynotes.controller.note;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import ru.igornikitin.studynotes.config.PostgresTestConfig;
import ru.igornikitin.studynotes.service.auth.RegistrationService;
import ru.igornikitin.studynotes.service.auth.StudyNotesUserDetails;

/**
 * Проверяет личные теги через формы заметок и фильтр списка.
 * Каждый запрос завершает свою транзакцию, чтобы проверить откат при выборе чужого тега.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
@ActiveProfiles("test")
class NoteTagIntegrationTest {

    /** Адрес формы редактирования заметки и её тегов. */
    private static final String EDIT_NOTE = "/notes/{noteId}/edit";

    private final MockMvc mockMvc;
    private final JdbcClient jdbcClient;
    private final RegistrationService registrationService;
    private final UserDetailsService userDetailsService;

    private StudyNotesUserDetails owner;
    private StudyNotesUserDetails otherUser;

    /** Подключает формы приложения, учётные записи и тестовый PostgreSQL. */
    @Autowired
    NoteTagIntegrationTest(MockMvc mockMvc, JdbcClient jdbcClient, RegistrationService registrationService,
                           UserDetailsService userDetailsService) {
        this.mockMvc = mockMvc;
        this.jdbcClient = jdbcClient;
        this.registrationService = registrationService;
        this.userDetailsService = userDetailsService;
    }

    /** Создаёт двух пользователей с независимыми наборами тегов. */
    @BeforeEach
    void registerUsers() {
        owner = registerUser("tag-owner");
        otherUser = registerUser("other-tag-owner");
    }

    /** Удаляет только данные участников текущего теста. Связи заметок с тегами удаляются каскадно. */
    @AfterEach
    void removeTestData() {
        List<Long> userIds = List.of(owner.getUserId(), otherUser.getUserId());
        jdbcClient.sql("DELETE FROM notes WHERE owner_id IN (:userIds)").param("userIds", userIds).update();
        jdbcClient.sql("DELETE FROM tags WHERE owner_id IN (:userIds)").param("userIds", userIds).update();
        jdbcClient.sql("DELETE FROM users WHERE id IN (:userIds)").param("userIds", userIds).update();
    }

    @Test
    @DisplayName("Пустые названия тегов пропускаются, а регистр и пробелы по краям не создают дубликатов")
    void createsDistinctTagsAndAssignsThemToNewNote() throws Exception {
        long noteId = createNote(owner, "Коллекции", "  Java  ", "java", "   ", "JVM");

        assertThat(tagNames(owner)).containsExactlyInAnyOrder("Java", "JVM");
        assertThat(assignedTagIds(noteId)).containsExactlyInAnyOrder(tagId(owner, "Java"), tagId(owner, "JVM"));
    }

    @Test
    @DisplayName("Новые и выбранные теги назначаются заметке без дубликатов")
    void assignsExistingAndNewTagsWithoutDuplicates() throws Exception {
        long firstNoteId = createNote(owner, "Интерфейсы", "Java", "JVM");
        Long javaId = tagId(owner, "Java");
        Long jvmId = tagId(owner, "JVM");

        mockMvc.perform(post("/notes").with(user(owner)).with(csrf())
                        .param("title", "Компоненты")
                        .param("tagIds", javaId.toString(), jvmId.toString())
                        .param("newTagNames", " JAVA ", "Spring"))
                .andExpect(redirectedUrl("/notes"));

        assertThat(tagNames(owner)).containsExactlyInAnyOrder("Java", "JVM", "Spring");
        assertThat(assignedTagIds(firstNoteId)).containsExactlyInAnyOrder(javaId, jvmId);
        assertThat(assignedTagIds(noteId(owner, "Компоненты")))
                .containsExactlyInAnyOrder(javaId, jvmId, tagId(owner, "Spring"));
    }

    @Test
    @DisplayName("Изменение тегов одной заметки не затрагивает другие заметки")
    void changesTagsOnlyOnEditedNote() throws Exception {
        long editedNoteId = createNote(owner, "Репозитории", "Java", "JDBC");
        long otherNoteId = createNote(owner, "Доступ к БД", "JDBC", "Spring");
        Long javaId = tagId(owner, "Java");
        Long jdbcId = tagId(owner, "JDBC");
        Long springId = tagId(owner, "Spring");

        mockMvc.perform(get(EDIT_NOTE, editedNoteId).with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("form", hasProperty("tagIds", is(Set.of(javaId, jdbcId)))));

        mockMvc.perform(post(EDIT_NOTE, editedNoteId).with(user(owner)).with(csrf())
                        .param("title", "Репозитории")
                        .param("tagIds", javaId.toString(), springId.toString())
                        .param("newTagNames", "JPA"))
                .andExpect(redirectedUrl("/notes"));

        assertThat(assignedTagIds(editedNoteId)).containsExactlyInAnyOrder(javaId, springId, tagId(owner, "JPA"));
        assertThat(assignedTagIds(otherNoteId)).containsExactlyInAnyOrder(jdbcId, springId);
    }

    @Test
    @DisplayName("После снятия всех тегов с заметки они остаются доступны для выбора")
    void removesAllAssignmentsWithoutDeletingTags() throws Exception {
        long noteId = createNote(owner, "Контейнер", "Java", "Spring");

        mockMvc.perform(post(EDIT_NOTE, noteId).with(user(owner)).with(csrf())
                        .param("title", "Контейнер").param("newTagNames", ""))
                .andExpect(redirectedUrl("/notes"));

        assertThat(noteTitles(owner)).containsExactly("Контейнер");
        assertThat(assignedTagIds(noteId)).isEmpty();
        assertThat(tagNames(owner)).containsExactlyInAnyOrder("Java", "Spring");
    }

    @Test
    @DisplayName("Фильтр требует все выбранные теги и допускает дополнительные")
    void filtersByAllSelectedTagsIncludingNotesWithExtraTags() throws Exception {
        createNote(owner, "Внедрение зависимостей", "Java", "Spring");
        createNote(owner, "Транзакции", "Java", "Spring", "SQL");
        createNote(owner, "Итераторы", "Java");
        createNote(owner, "Конфигурация", "Spring");
        createNote(owner, "Черновик");

        mockMvc.perform(get("/notes").with(user(owner))
                        .param("tagIds", tagId(owner, "Java").toString(), tagId(owner, "Spring").toString()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("notes", hasSize(2)))
                .andExpect(content().string(containsString("Внедрение зависимостей")))
                .andExpect(content().string(containsString("Транзакции")))
                .andExpect(content().string(not(containsString("Итераторы"))))
                .andExpect(content().string(not(containsString("Конфигурация"))))
                .andExpect(content().string(not(containsString("Черновик"))));
    }

    @Test
    @DisplayName("При отсутствии совпадений список пуст до сброса фильтра")
    void emptyIntersectionDoesNotFallBackToAllNotes() throws Exception {
        createNote(owner, "Потоки", "Java");
        createNote(owner, "Индексы", "SQL");
        createNote(otherUser, "Чужая заметка", "Java", "SQL");

        mockMvc.perform(get("/notes").with(user(owner))
                        .param("tagIds", tagId(owner, "Java").toString(), tagId(owner, "SQL").toString()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("notes", hasSize(0)));

        mockMvc.perform(get("/notes").with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("notes", hasSize(2)))
                .andExpect(content().string(not(containsString("Чужая заметка"))));
    }

    @Test
    @DisplayName("Одноимённые теги разных пользователей независимы")
    void separatesTagsWithSameNameByOwner() throws Exception {
        long firstNoteId = createNote(owner, "Классы", "Java");
        long secondNoteId = createNote(otherUser, "Объекты", "Java");

        Long firstTagId = tagId(owner, "Java");
        Long secondTagId = tagId(otherUser, "Java");
        assertThat(firstTagId).isNotEqualTo(secondTagId);
        assertThat(assignedTagIds(firstNoteId)).containsExactly(firstTagId);
        assertThat(assignedTagIds(secondNoteId)).containsExactly(secondTagId);
    }

    @Test
    @DisplayName("В фильтре и формах заметок доступны только свои теги")
    void hidesAnotherUsersTagsFromFilterAndForms() throws Exception {
        long noteId = createNote(owner, "Вопрос", "Мой тег");
        createNote(otherUser, "Другой вопрос", "Скрытый тег");

        for (var request : List.of(get("/notes"), get("/notes/new"), get(EDIT_NOTE, noteId))) {
            mockMvc.perform(request.with(user(owner)))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Мой тег")))
                    .andExpect(content().string(not(containsString("Скрытый тег"))));
        }
    }

    @Test
    @DisplayName("При выборе чужого тега новая заметка не сохраняется")
    void rollsBackNoteCreationWithForeignTag() throws Exception {
        createNote(otherUser, "Другой вопрос", "Скрытый тег");
        Long foreignId = tagId(otherUser, "Скрытый тег");

        mockMvc.perform(post("/notes").with(user(owner)).with(csrf())
                        .param("title", "Новая заметка")
                        .param("tagIds", foreignId.toString())
                        .param("newTagNames", "Новый тег"))
                .andExpect(status().isNotFound());

        assertThat(noteTitles(owner)).isEmpty();
        assertThat(tagNames(owner)).isEmpty();
    }

    @Test
    @DisplayName("Чужой тег среди выбранных отменяет изменения заголовка и тегов заметки")
    void rollsBackEditWithMixedOwnershipTags() throws Exception {
        long noteId = createNote(owner, "Исходный вопрос", "Личный тег");
        long otherNoteId = createNote(otherUser, "Другой вопрос", "Скрытый тег");
        Long ownId = tagId(owner, "Личный тег");
        Long foreignId = tagId(otherUser, "Скрытый тег");

        mockMvc.perform(post(EDIT_NOTE, noteId).with(user(owner)).with(csrf())
                        .param("title", "Новый вопрос")
                        .param("tagIds", ownId.toString(), foreignId.toString())
                        .param("newTagNames", "Новый тег"))
                .andExpect(status().isNotFound());

        assertThat(noteTitles(owner)).containsExactly("Исходный вопрос");
        assertThat(tagNames(owner)).containsExactly("Личный тег");
        assertThat(assignedTagIds(noteId)).containsExactly(ownId);
        assertThat(assignedTagIds(otherNoteId)).containsExactly(foreignId);
    }

    @Test
    @DisplayName("Фильтр с чужим тегом возвращает 404, даже если среди выбранных есть свои теги")
    void rejectsForeignTagInFilter() throws Exception {
        createNote(owner, "Вопрос", "Личный тег");
        createNote(otherUser, "Другой вопрос", "Скрытый тег");
        String foreignId = tagId(otherUser, "Скрытый тег").toString();

        mockMvc.perform(get("/notes").with(user(owner)).param("tagIds", foreignId))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/notes").with(user(owner))
                        .param("tagIds", tagId(owner, "Личный тег").toString(), foreignId))
                .andExpect(status().isNotFound());
    }

    /** Загружает пользователя с идентификатором для запросов через Spring Security. */
    private StudyNotesUserDetails registerUser(String login) {
        registrationService.register(login, "test-password");
        return (StudyNotesUserDetails) userDetailsService.loadUserByUsername(login);
    }

    /** Сохраняет заметку через форму и возвращает её идентификатор. */
    private long createNote(StudyNotesUserDetails author, String title, String... tagNames) throws Exception {
        var request = post("/notes").with(user(author)).with(csrf()).param("title", title);
        if (tagNames.length > 0) {
            request.param("newTagNames", tagNames);
        }
        mockMvc.perform(request).andExpect(redirectedUrl("/notes"));
        return noteId(author, title);
    }

    /** Находит заметку по уникальному в рамках теста заголовку. */
    private long noteId(StudyNotesUserDetails author, String title) {
        return jdbcClient.sql("SELECT id FROM notes WHERE owner_id = ? AND title = ?")
                .params(author.getUserId(), title).query(Long.class).single();
    }

    /** Находит личный тег по сохранённому названию с учётом регистра. */
    private Long tagId(StudyNotesUserDetails author, String name) {
        return jdbcClient.sql("SELECT id FROM tags WHERE owner_id = ? AND name = ?")
                .params(author.getUserId(), name).query(Long.class).single();
    }

    /** Читает фактические назначения независимо от фильтра списка. */
    private List<Long> assignedTagIds(long noteId) {
        return jdbcClient.sql("SELECT tag_id FROM note_tags WHERE note_id = ?").param(noteId).query(Long.class).list();
    }

    /** Возвращает названия тегов выбранного пользователя. */
    private List<String> tagNames(StudyNotesUserDetails author) {
        return jdbcClient.sql("SELECT name FROM tags WHERE owner_id = ?").param(author.getUserId())
                .query(String.class).list();
    }

    /** Возвращает заголовки пользователя после завершения транзакции запроса. */
    private List<String> noteTitles(StudyNotesUserDetails author) {
        return jdbcClient.sql("SELECT title FROM notes WHERE owner_id = ?").param(author.getUserId())
                .query(String.class).list();
    }
}
