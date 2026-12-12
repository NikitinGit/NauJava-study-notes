package ru.igornikitin.studynotes.controller.note;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ru.igornikitin.studynotes.service.auth.StudyNotesUserDetails;
import ru.igornikitin.studynotes.service.note.NoteReviewService;

/** Показывает личные заметки в режиме «Вопрос — ответ» и принимает самооценку. */
@Controller
@RequestMapping("/notes/review")
@RequiredArgsConstructor
public class NoteReviewController {

    private final NoteReviewService noteReviewService;

    /** Показывает заголовок каждой заметки как вопрос, а её текст как раскрываемый ответ. */
    @GetMapping
    public String showReview(@AuthenticationPrincipal StudyNotesUserDetails currentUser, Model model) {
        model.addAttribute("notes", noteReviewService.findNotesForReview(currentUser.getUserId()));
        return "notes/note-review";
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
