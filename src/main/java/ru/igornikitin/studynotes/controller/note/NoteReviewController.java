package ru.igornikitin.studynotes.controller.note;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ru.igornikitin.studynotes.controller.SiteHeader;
import ru.igornikitin.studynotes.service.auth.StudyNotesUserDetails;
import ru.igornikitin.studynotes.service.note.NoteReviewService;

/** Управляет повторением личных заметок и показывает статистику ответов. */
@Controller
@RequestMapping("/notes/review")
@RequiredArgsConstructor
public class NoteReviewController {

    /** Количество попыток на одной странице истории повторений. */
    private static final int HISTORY_PAGE_SIZE = 10;

    private final NoteReviewService noteReviewService;
    private final ReviewCountSubscriptions reviewCountSubscriptions;

    /** Показывает заголовок каждой заметки как вопрос, а её текст как раскрываемый ответ. */
    @GetMapping
    public String showReview(@AuthenticationPrincipal StudyNotesUserDetails currentUser,
                             HttpServletRequest request, Model model) {
        SiteHeader.addMonitoringAccess(model, request);
        model.addAttribute("notes", noteReviewService.findNotesForReview(currentUser.getUserId()));
        return "notes/note-review";
    }

    /** Показывает общую статистику и выбранную страницу истории текущего пользователя. */
    @GetMapping("/statistics")
    public String showStatistics(@AuthenticationPrincipal StudyNotesUserDetails currentUser,
                                 @RequestParam(defaultValue = "1") int page, Model model) {
        Long ownerId = currentUser.getUserId();
        var statistics = noteReviewService.getStatistics(ownerId);
        model.addAttribute("statistics", statistics);
        if (statistics.totalAnswers() > 0) {
            int pageCount = Math.toIntExact(Math.ceilDiv(statistics.totalAnswers(), HISTORY_PAGE_SIZE));
            int currentPage = Math.clamp(page, 1, pageCount);
            var pageable = PageRequest.of(currentPage - 1, HISTORY_PAGE_SIZE);
            model.addAttribute("history", noteReviewService.findHistory(ownerId, pageable));
            model.addAttribute("page", currentPage);
            model.addAttribute("pageCount", pageCount);
        }
        return "notes/review-statistics";
    }

    /** Возвращает карточки текущего пользователя для окна «К повторению». */
    @GetMapping("/due")
    public String showReviewQueue(@AuthenticationPrincipal StudyNotesUserDetails currentUser, Model model) {
        model.addAttribute("notes", noteReviewService.findNotesDueForReview(currentUser.getUserId()));
        model.addAttribute("inQueue", true);
        return "fragments/review-cards";
    }

    /** Принимает самооценку из очереди без перехода на страницу всех карточек. */
    @PostMapping("/due/{noteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void recordQueueResult(@PathVariable Long noteId, @RequestParam boolean remembered,
                                  @AuthenticationPrincipal StudyNotesUserDetails currentUser) {
        noteReviewService.record(noteId, currentUser.getUserId(), remembered);
    }

    /** Открывает поток уведомлений и сразу передаёт число доступных повторений текущего пользователя. */
    @GetMapping(value = "/count/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> subscribeToReviewCount(@AuthenticationPrincipal StudyNotesUserDetails currentUser,
                                                            HttpServletRequest request) throws IOException {
        String sessionId = request.getRequestedSessionId();
        if (sessionId == null) {
            return ResponseEntity.noContent().build();
        }

        SseEmitter emitter = reviewCountSubscriptions.subscribe(currentUser.getUserId(), sessionId);
        // Пока БД считала заметки, пользователь мог выйти или сменить аккаунт в другой вкладке.
        if (!request.isRequestedSessionIdValid()) {
            reviewCountSubscriptions.closeSessionStreams(sessionId);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(emitter);
    }

    /** Записывает попытку и возвращает пользователя к оценённому вопросу. */
    @PostMapping("/{noteId}")
    public String recordResult(@PathVariable Long noteId, @RequestParam boolean remembered,
                               @AuthenticationPrincipal StudyNotesUserDetails currentUser,
                               RedirectAttributes redirectAttributes) {
        noteReviewService.record(noteId, currentUser.getUserId(), remembered);
        redirectAttributes.addAttribute("noteId", noteId);
        return "redirect:/notes/review#note-{noteId}";
    }
}
