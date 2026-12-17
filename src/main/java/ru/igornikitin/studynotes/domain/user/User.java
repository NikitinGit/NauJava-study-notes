package ru.igornikitin.studynotes.domain.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import ru.igornikitin.studynotes.domain.audit.AuditedEntity;

/** Учётная запись владельца заметок и учебных карточек. */
@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends AuditedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String login;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "text")
    private UserRole role;

    /** Убирает пробелы по краям логина так же, как Spring Security при входе. */
    public static String normalizeLogin(String login) {
        return login == null ? "" : login.trim();
    }

    /** Создаёт учётную запись с логином и заранее вычисленным BCrypt-хешем пароля. */
    public static User register(String login, String passwordHash) {
        return new User(login, passwordHash);
    }

    /** При самостоятельной регистрации выдаётся только роль обычного пользователя. */
    private User(String login, String passwordHash) {
        String normalizedLogin = normalizeLogin(login);
        if (normalizedLogin.isBlank()) {
            throw new IllegalArgumentException("Укажите логин");
        }
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Укажите хеш пароля");
        }
        this.login = normalizedLogin;
        this.passwordHash = passwordHash;
        this.role = UserRole.USER;
    }
}
