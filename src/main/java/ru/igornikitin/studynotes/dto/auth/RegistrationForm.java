package ru.igornikitin.studynotes.dto.auth;

import java.nio.charset.StandardCharsets;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.CodePointLength;

import ru.igornikitin.studynotes.domain.user.User;

/** Данные HTML-формы регистрации. */
@Getter
@Setter
public class RegistrationForm {

    /** Максимальная длина пароля в байтах для BCrypt. */
    public static final int BCRYPT_MAX_PASSWORD_BYTES = 72;

    @NotBlank(message = "{registration.login.required}")
    @CodePointLength(max = 50, message = "{registration.login.tooLong}")
    private String login;

    @NotBlank(message = "{registration.password.required}")
    private String password;

    /** Приводит логин к сохраняемому виду до проверки его длины. */
    public void setLogin(String login) {
        this.login = User.normalizeLogin(login);
    }

    /** Проверяет длину пароля в кодировке UTF-8. */
    public boolean passwordExceedsBcryptLimit() {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_PASSWORD_BYTES;
    }
}
