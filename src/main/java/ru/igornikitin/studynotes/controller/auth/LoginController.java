package ru.igornikitin.studynotes.controller.auth;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Отображает форму входа, которую обрабатывает Spring Security. */
@Controller
public class LoginController {

    /** Открывает страницу входа. */
    @GetMapping("/login")
    public String login() {
        return "login";
    }
}
