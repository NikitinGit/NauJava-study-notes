package ru.igornikitin.studynotes.controller;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Главная страница приложения. */
@Controller
public class HomeController {

    /** Передаёт в представление логин пользователя с активной сессией. */
    @GetMapping({"/", "/index.html"})
    public String home(Principal principal, Model model) {
        if (principal != null) {
            model.addAttribute("login", principal.getName());
        }
        return "home";
    }
}
