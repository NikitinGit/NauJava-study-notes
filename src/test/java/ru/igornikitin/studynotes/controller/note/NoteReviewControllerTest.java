package ru.igornikitin.studynotes.controller.note;

import static java.time.temporal.ChronoUnit.MICROS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import ru.igornikitin.studynotes.config.PostgresTestConfig;
import ru.igornikitin.studynotes.domain.note.Note;
import ru.igornikitin.studynotes.domain.note.NoteReview;
import ru.igornikitin.studynotes.dto.note.NoteReviewItemDto;
import ru.igornikitin.studynotes.dto.note.ReviewHistoryItemDto;
import ru.igornikitin.studynotes.dto.note.ReviewStatisticsDto;
import ru.igornikitin.studynotes.service.auth.RegistrationService;
import ru.igornikitin.studynotes.service.auth.StudyNotesUserDetails;
import ru.igornikitin.studynotes.service.note.NoteReviewService;

/** Проверяет повторение карточек через обе формы с управляемым временем и реальной БД. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
@ActiveProfiles("test")
@Transactional
class NoteReviewControllerTest {

    /** Начало занятия по серверным часам. */
    private static final Instant FIRST_ANSWER_AT = Instant.parse("2026-12-15T09:00:00Z");

    /** Отправка самооценки на странице «Вопрос — ответ». */
    private static final String REVIEW_ANSWER = "/notes/review/{noteId}";

    /** Отправка самооценки из очереди доступных повторений. */
    private static final String QUEUE_ANSWER = "/notes/review/due/{noteId}";

    private final MockMvc mockMvc;
    private final EntityManager entityManager;
    private final RegistrationService registrationService;
    private final UserDetailsService userDetailsService;
    private final NoteReviewService noteReviewService;

    @MockitoBean(enforceOverride = true)
    private Clock clock;

    private StudyNotesUserDetails owner;
    private NoteReviewItemDto card;

    /** Подключает MVC и сервисы приложения к тестовой базе. */
    @Autowired
    NoteReviewControllerTest(MockMvc mockMvc, EntityManager entityManager, RegistrationService registrationService,
                             UserDetailsService userDetailsService, NoteReviewService noteReviewService) {
        this.mockMvc = mockMvc;
        this.entityManager = entityManager;
        this.registrationService = registrationService;
        this.userDetailsService = userDetailsService;
        this.noteReviewService = noteReviewService;
    }

    /** Новая заметка ещё не имеет истории и срока следующего повторения. */
    @BeforeEach
    void prepareNewCard() {
        when(clock.instant()).thenReturn(FIRST_ANSWER_AT);
        owner = registerUser("review-owner");
        Note note = Note.create(owner.getUserId(), "Что такое JVM?", "Виртуальная машина Java");
        entityManager.persist(note);
        card = new NoteReviewItemDto(note.getId(), note.getTitle(), note.getContent());
    }

    @Test
    @DisplayName("Новая карточка доступна сразу и показывает вопрос со скрытым ответом и двумя самооценками")
    void presentsNewCardWithCollapsedAnswer() throws Exception {
        assertQueue(List.of(card));
        String page = mockMvc.perform(get("/notes/review").with(user(owner)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page).doesNotContainPattern("<details\\b[^>]*\\bopen\\b")
                .containsSubsequence("<details", "<summary", card.title(), "</summary>", card.content(),
                        "value=\"true\"", "Вспомнил", "value=\"false\"", "Забыл", "</details>");
        assertThat(storedDueDate()).isNull();
        assertThat(storedReviews()).isEmpty();
    }

    @Test
    @DisplayName("После «Забыл» карточка остаётся в списке и возвращается в очередь ровно через 20 минут")
    void makesForgottenCardDueAtExactDeadline() throws Exception {
        answerFromQueue(false);
        Instant due = FIRST_ANSWER_AT.plus(Duration.ofMinutes(20));
        assertThat(storedDueDate()).isEqualTo(due);
        assertThat(storedReviews()).singleElement().satisfies(review -> {
            assertThat(review.isRemembered()).isFalse();
            assertThat(review.getAnsweredAt()).isEqualTo(FIRST_ANSWER_AT);
        });

        when(clock.instant()).thenReturn(due.minus(1, MICROS));
        assertQueue(List.of());
        mockMvc.perform(get("/notes/review").with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("notes", List.of(card)));

        when(clock.instant()).thenReturn(due);
        assertQueue(List.of(card));
        answerFromQueue(true);

        assertThat(storedDueDate()).isEqualTo(due.plus(Duration.ofHours(1)));
        assertThat(storedReviews()).extracting(NoteReview::getAnsweredAt).containsExactly(FIRST_ANSWER_AT, due);
        assertQueue(List.of());
    }

    @Test
    @DisplayName("Два своевременных «Вспомнил» из разных форм дают интервал FSRS в четыре дня")
    void schedulesFromHistoryAcrossBothForms() throws Exception {
        answerFromReviewPage(true);
        Instant secondAnswerAt = FIRST_ANSWER_AT.plus(Duration.ofHours(1));
        assertThat(storedDueDate()).isEqualTo(secondAnswerAt);

        when(clock.instant()).thenReturn(secondAnswerAt);
        answerFromQueue(true);

        assertThat(storedDueDate()).isEqualTo(secondAnswerAt.plus(Duration.ofDays(4)));
        assertThat(storedReviews()).extracting(NoteReview::isRemembered).containsExactly(true, true);
    }

    @DisplayName("Досрочный ответ не меняет историю и срок повторения")
    @ParameterizedTest(name = "{argumentSetName}")
    @MethodSource("earlyAnswers")
    void ignoresEarlyAnswersInBothForms(boolean firstAnswer, boolean earlyAnswer) throws Exception {
        answerFromReviewPage(firstAnswer);
        Instant due = storedDueDate();
        assertThat(due).isAfter(FIRST_ANSWER_AT);
        List<NoteReview> originalHistory = storedReviews();
        assertThat(originalHistory).extracting(NoteReview::isRemembered).containsExactly(firstAnswer);

        answerFromReviewPage(earlyAnswer);
        assertThat(storedDueDate()).isEqualTo(due);
        assertThat(storedReviews()).usingRecursiveComparison().isEqualTo(originalHistory);

        when(clock.instant()).thenReturn(due.minus(1, MICROS));
        answerFromQueue(earlyAnswer);
        assertThat(storedDueDate()).isEqualTo(due);
        assertThat(storedReviews()).usingRecursiveComparison().isEqualTo(originalHistory);
    }

    /** Все сочетания принятого и досрочного ответов. */
    private static List<Arguments> earlyAnswers() {
        return List.of(
                Arguments.argumentSet("«Вспомнил» → «Вспомнил»", true, true),
                Arguments.argumentSet("«Вспомнил» → «Забыл»", true, false),
                Arguments.argumentSet("«Забыл» → «Вспомнил»", false, true),
                Arguments.argumentSet("«Забыл» → «Забыл»", false, false));
    }

    @Test
    @DisplayName("При опоздании отсчёт идёт от ответа, а в статистику попадают только принятые попытки")
    void countsOnlyAcceptedReviewsAndSchedulesFromLateAnswer() throws Exception {
        answerFromReviewPage(true);
        answerFromReviewPage(false);
        Instant lateAnswerAt = FIRST_ANSWER_AT.plus(Duration.ofHours(3));
        when(clock.instant()).thenReturn(lateAnswerAt);
        answerFromQueue(false);

        assertThat(storedDueDate()).isEqualTo(lateAnswerAt.plus(Duration.ofMinutes(20)));
        mockMvc.perform(get("/notes/review/statistics").with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("statistics", new ReviewStatisticsDto(2, 1)))
                .andExpect(model().attribute("history", List.of(
                        new ReviewHistoryItemDto(card.id(), card.title(), lateAnswerAt, false),
                        new ReviewHistoryItemDto(card.id(), card.title(), FIRST_ANSWER_AT, true))));
    }

    @DisplayName("Ответ на чужую карточку возвращает 404 и не меняет историю и срок")
    @ParameterizedTest(name = "POST {0}", quoteTextArguments = false)
    @ValueSource(strings = {REVIEW_ANSWER, QUEUE_ANSWER})
    void rejectsAnswersToAnotherUsersCard(String path) throws Exception {
        StudyNotesUserDetails otherUser = registerUser("other-reviewer");

        mockMvc.perform(post(path, card.id()).with(user(otherUser)).with(csrf()).param("remembered", "true"))
                .andExpect(status().isNotFound());

        assertThat(storedDueDate()).isNull();
        assertThat(storedReviews()).isEmpty();
    }

    /** Загружает пользователя с идентификатором владельца для Spring Security. */
    private StudyNotesUserDetails registerUser(String login) {
        registrationService.register(login, "test-password");
        return (StudyNotesUserDetails) userDetailsService.loadUserByUsername(login);
    }

    /** Проверяет список в окне повторения и связанный с ним счётчик. */
    private void assertQueue(List<NoteReviewItemDto> expected) throws Exception {
        mockMvc.perform(get("/notes/review/due").with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("notes", expected));
        assertThat(noteReviewService.countNotesDueForReview(owner.getUserId())).isEqualTo(expected.size());
    }

    /** После отправки ответа браузер возвращается к той же карточке. */
    private void answerFromReviewPage(boolean remembered) throws Exception {
        mockMvc.perform(post(REVIEW_ANSWER, card.id()).with(user(owner)).with(csrf())
                        .param("remembered", Boolean.toString(remembered)))
                .andExpect(redirectedUrl("/notes/review#note-" + card.id()));
    }

    /** Ответ из очереди обрабатывается без перезагрузки страницы. */
    private void answerFromQueue(boolean remembered) throws Exception {
        mockMvc.perform(post(QUEUE_ANSWER, card.id()).with(user(owner)).with(csrf())
                        .param("remembered", Boolean.toString(remembered)))
                .andExpect(status().isNoContent());
    }

    /** Синхронизирует изменения с PostgreSQL и перечитывает срок без кеша JPA. */
    private Instant storedDueDate() {
        entityManager.flush();
        entityManager.clear();
        return entityManager.find(Note.class, card.id()).getNextReviewAt();
    }

    /** Отделяет записи от контекста JPA, чтобы следующий запрос не изменил исходный снимок истории. */
    private List<NoteReview> storedReviews() {
        List<NoteReview> reviews = entityManager.createQuery("""
                        SELECT review FROM NoteReview review
                        WHERE review.noteId = :noteId
                        ORDER BY review.id
                        """, NoteReview.class)
                .setParameter("noteId", card.id())
                .getResultList();
        entityManager.clear();
        return reviews;
    }
}
