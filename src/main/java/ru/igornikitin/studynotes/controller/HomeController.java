package ru.igornikitin.studynotes.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import ru.igornikitin.studynotes.domain.user.UserRole;

/** Главная страница приложения. */
@Controller
public class HomeController {

    /** Передаёт на главную страницу логин и право видеть ссылку на мониторинг. */
    @GetMapping({"/", "/index.html"})
    public String home(HttpServletRequest request, Model model) {
        String login = request.getRemoteUser();
        if (login != null) {
            model.addAttribute("login", login);
            model.addAttribute("canViewMonitoring", request.isUserInRole(UserRole.ADMIN.name()));
        }
        return "home";
    }
}
