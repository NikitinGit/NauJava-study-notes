package ru.igornikitin.studynotes.controller;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import ru.igornikitin.studynotes.domain.user.UserRole;
import ru.igornikitin.studynotes.service.auth.StudyNotesUserDetails;
import ru.igornikitin.studynotes.service.note.NoteService;

/** Главная страница приложения. */
@Controller
@RequiredArgsConstructor
public class HomeController {

    private final NoteService noteService;

    /** Показывает примеры гостю, а владельцу заметок предлагает начать занятие. */
    @GetMapping({"/", "/index.html"})
    public String home(@AuthenticationPrincipal StudyNotesUserDetails currentUser,
                       HttpServletRequest request, Model model) {
        String login = request.getRemoteUser();
        if (login != null) {
            model.addAttribute("login", login);
            model.addAttribute("hasNotes", currentUser != null && noteService.hasNotes(currentUser.getUserId()));
            model.addAttribute("canViewMonitoring", request.isUserInRole(UserRole.ADMIN.name()));
        }
        return "home";
    }
}
