package ru.igornikitin.studynotes.controller.auth;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ru.igornikitin.studynotes.dto.auth.RegistrationForm;
import ru.igornikitin.studynotes.service.auth.LoginAlreadyTakenException;
import ru.igornikitin.studynotes.service.auth.RegistrationService;

/** Показывает форму регистрации и обрабатывает её отправку. */
@Controller
@RequiredArgsConstructor
public class RegistrationController {

    /** Имя шаблона формы регистрации. */
    private static final String REGISTRATION_VIEW = "registration";

    private final RegistrationService registrationService;

    /** Передаёт форме минимальную длину нового пароля в символах. */
    @ModelAttribute("minPasswordLength")
    public int minPasswordLength() {
        return RegistrationForm.MIN_PASSWORD_LENGTH;
    }

    /** Передаёт форме ограничение BCrypt на размер пароля в UTF-8. */
    @ModelAttribute("maxPasswordBytes")
    public int maxPasswordBytes() {
        return RegistrationForm.BCRYPT_MAX_PASSWORD_BYTES;
    }

    /** Открывает пустую форму или подтверждение после успешной регистрации. */
    @GetMapping("/registration")
    public String showForm(Model model) {
        model.addAttribute("form", new RegistrationForm());
        return REGISTRATION_VIEW;
    }

    /** Регистрирует пользователя или возвращает форму с ошибками у соответствующих полей. */
    @PostMapping("/registration")
    public String register(@Valid @ModelAttribute("form") RegistrationForm form, BindingResult errors,
                           RedirectAttributes redirectAttributes) {
        if (!errors.hasFieldErrors("password") && form.passwordExceedsBcryptLimit()) {
            errors.rejectValue("password", "registration.password.tooLong",
                    new Object[]{RegistrationForm.BCRYPT_MAX_PASSWORD_BYTES}, null);
        }

        // Возвращаем форму, чтобы показать ошибки рядом с соответствующими полями.
        if (errors.hasErrors()) {
            return REGISTRATION_VIEW;
        }

        try {
            registrationService.register(form.getLogin(), form.getPassword());
        } catch (LoginAlreadyTakenException ex) {
            errors.rejectValue("login", "registration.login.taken");
            return REGISTRATION_VIEW;
        }

        redirectAttributes.addFlashAttribute("registered", true);
        return "redirect:/registration";
    }
}
