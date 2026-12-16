package ru.igornikitin.studynotes.controller.api;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Выдаёт CSRF-токен клиентам, которые работают без HTML-форм. */
@RestController
public class CsrfController {

    /** После входа клиент запрашивает новый токен для изменения заметок. */
    @GetMapping("/api/csrf")
    public CsrfToken getToken(CsrfToken token) {
        return token;
    }
}
