package ru.igornikitin.studynotes.dto.auth;

import java.nio.charset.StandardCharsets;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import org.hibernate.validator.constraints.CodePointLength;

import ru.igornikitin.studynotes.domain.user.User;

/** Данные HTML-формы регистрации. */
@Getter
public class RegistrationForm {

    /** Минимальная длина нового пароля в символах Unicode. */
    public static final int MIN_PASSWORD_LENGTH = 8;

    /** Максимальная длина пароля в байтах для BCrypt. */
    public static final int BCRYPT_MAX_PASSWORD_BYTES = 72;

    @NotBlank(message = "{registration.login.required}")
    @CodePointLength(max = 50, message = "{registration.login.tooLong}")
    private String login;

    @NotBlank(message = "{registration.password.required}")
    @CodePointLength(min = MIN_PASSWORD_LENGTH, message = "{registration.password.tooShort}")
    private String password;

    /** Приводит логин к сохраняемому виду до проверки его длины. */
    public void setLogin(String login) {
        this.login = User.normalizeLogin(login);
    }

    /** Считает пустой пароль отсутствующим, чтобы не показывать вторую ошибку о его длине. */
    public void setPassword(String password) {
        this.password = password != null && password.isBlank() ? null : password;
    }

    /** Проверяет длину пароля в кодировке UTF-8. */
    public boolean passwordExceedsBcryptLimit() {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_PASSWORD_BYTES;
    }
}
