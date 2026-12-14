package ru.igornikitin.studynotes.controller.note;

import java.util.Set;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ru.igornikitin.studynotes.dto.note.NoteForm;
import ru.igornikitin.studynotes.service.auth.StudyNotesUserDetails;
import ru.igornikitin.studynotes.service.note.NoteService;
import ru.igornikitin.studynotes.service.tag.TagService;

/** Управляет личными заметками вошедшего пользователя. */
@Controller
@RequestMapping("/notes")
@RequiredArgsConstructor
public class NoteController {

    /** Имя шаблона списка личных заметок. */
    private static final String NOTE_LIST_VIEW = "notes/note-list";

    /** Общая форма создания и редактирования заметки. */
    private static final String NOTE_FORM_VIEW = "notes/note-form";

    /** Шаблон подтверждения удаления заметки. */
    private static final String DELETE_NOTE_CONFIRMATION_VIEW = "notes/confirm-note-deletion";

    /** Возврат к списку после сохранения или удаления заметки. */
    private static final String REDIRECT_TO_NOTE_LIST = "redirect:/notes";

    private final NoteService noteService;
    private final TagService tagService;

    /** Показывает личные заметки со всеми выбранными тегами или весь список без фильтра. */
    @GetMapping
    public String listNotes(@AuthenticationPrincipal StudyNotesUserDetails currentUser,
                            @RequestParam(defaultValue = "") Set<Long> tagIds, Model model) {
        Long ownerId = currentUser.getUserId();
        model.addAttribute("tagFilter", tagService.getFilter(ownerId, tagIds));
        model.addAttribute("notes", noteService.findByOwnerAndTags(ownerId, tagIds));
        return NOTE_LIST_VIEW;
    }

    /** Показывает пустую форму новой заметки. */
    @GetMapping("/new")
    public String showForm(@AuthenticationPrincipal StudyNotesUserDetails currentUser, Model model) {
        model.addAttribute("form", new NoteForm());
        return renderForm(currentUser.getUserId(), model);
    }

    /** Сохраняет заметку от имени вошедшего пользователя или показывает ошибки формы. */
    @PostMapping
    public String create(@Valid @ModelAttribute("form") NoteForm form, BindingResult errors,
                         @AuthenticationPrincipal StudyNotesUserDetails currentUser,
                         Model model, RedirectAttributes redirectAttributes) {
        Long ownerId = currentUser.getUserId();
        if (errors.hasErrors()) {
            return renderForm(ownerId, model);
        }
        noteService.create(ownerId, form);
        redirectAttributes.addFlashAttribute("noteCreated", true);
        return REDIRECT_TO_NOTE_LIST;
    }

    /** Открывает форму с текстом заметки и отмеченными тегами владельца. */
    @GetMapping("/{noteId}/edit")
    public String showEditForm(@PathVariable Long noteId, @AuthenticationPrincipal StudyNotesUserDetails currentUser,
                               Model model) {
        Long ownerId = currentUser.getUserId();
        model.addAttribute("form", noteService.getEditForm(noteId, ownerId));
        model.addAttribute("noteId", noteId);
        return renderForm(ownerId, model);
    }

    /** Сохраняет правки владельца или возвращает форму с введёнными значениями и ошибками. */
    @PostMapping("/{noteId}/edit")
    public String update(@PathVariable Long noteId, @Valid @ModelAttribute("form") NoteForm form,
                         BindingResult errors, @AuthenticationPrincipal StudyNotesUserDetails currentUser,
                         Model model, RedirectAttributes redirectAttributes) {
        Long ownerId = currentUser.getUserId();
        if (errors.hasErrors()) {
            noteService.requireOwnership(noteId, ownerId);
            model.addAttribute("noteId", noteId);
            return renderForm(ownerId, model);
        }
        noteService.update(noteId, ownerId, form);
        redirectAttributes.addFlashAttribute("noteUpdated", true);
        return REDIRECT_TO_NOTE_LIST;
    }

    /** Загружает доступные теги при каждом показе формы, включая ошибки ввода. */
    private String renderForm(Long ownerId, Model model) {
        model.addAttribute("availableTags", tagService.findAllByOwnerId(ownerId));
        return NOTE_FORM_VIEW;
    }

    /** Показывает владельцу название заметки перед удалением. */
    @GetMapping("/{noteId}/delete")
    public String showDeleteConfirmation(@PathVariable Long noteId,
                                         @AuthenticationPrincipal StudyNotesUserDetails currentUser, Model model) {
        model.addAttribute("noteTitle", noteService.getTitleForDeletion(noteId, currentUser.getUserId()));
        model.addAttribute("noteId", noteId);
        return DELETE_NOTE_CONFIRMATION_VIEW;
    }

    /** Удаляет заметку текущего пользователя после подтверждения. */
    @PostMapping("/{noteId}/delete")
    public String delete(@PathVariable Long noteId, @AuthenticationPrincipal StudyNotesUserDetails currentUser,
                         RedirectAttributes redirectAttributes) {
        noteService.delete(noteId, currentUser.getUserId());
        redirectAttributes.addFlashAttribute("noteDeleted", true);
        return REDIRECT_TO_NOTE_LIST;
    }
}
