package ru.igornikitin.studynotes.service.auth;

import java.util.List;

import lombok.Getter;
import org.springframework.security.core.userdetails.User;

/** Учётные данные Spring Security с идентификатором владельца заметок. */
@Getter
public final class StudyNotesUserDetails extends User {

    private final Long userId;

    /** Создаёт учётные данные по записи из таблицы пользователей. */
    StudyNotesUserDetails(Long userId, String login, String passwordHash) {
        super(login, passwordHash, List.of());
        this.userId = userId;
    }
}
