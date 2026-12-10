package ru.igornikitin.studynotes.controller.note;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ru.igornikitin.studynotes.dto.note.NoteForm;
import ru.igornikitin.studynotes.service.auth.StudyNotesUserDetails;
import ru.igornikitin.studynotes.service.note.NoteService;

/** Обрабатывает форму создания личной заметки. */
@Controller
@RequestMapping("/notes")
@RequiredArgsConstructor
public class NoteController {

    /** Имя шаблона формы создания заметки. */
    private static final String CREATE_NOTE_VIEW = "notes/create-note";

    private final NoteService noteService;

    /** Показывает пустую форму новой заметки. */
    @GetMapping("/new")
    public String showForm(Model model) {
        model.addAttribute("form", new NoteForm());
        return CREATE_NOTE_VIEW;
    }

    /** Сохраняет заметку от имени вошедшего пользователя или показывает ошибки формы. */
    @PostMapping
    public String create(@Valid @ModelAttribute("form") NoteForm form, BindingResult errors,
                         @AuthenticationPrincipal StudyNotesUserDetails currentUser,
                         RedirectAttributes redirectAttributes) {
        if (errors.hasErrors()) {
            return CREATE_NOTE_VIEW;
        }
        noteService.create(currentUser.getUserId(), form.getTitle(), form.getContent());
        redirectAttributes.addFlashAttribute("noteCreated", true);
        return "redirect:/";
    }
}
