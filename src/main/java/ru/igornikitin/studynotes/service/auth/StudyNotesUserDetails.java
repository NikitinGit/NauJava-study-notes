package ru.igornikitin.studynotes.service.auth;

import lombok.Getter;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

import ru.igornikitin.studynotes.domain.user.UserRole;

/** Учётные данные Spring Security с идентификатором владельца заметок. */
@Getter
public final class StudyNotesUserDetails extends User {

    /** Префикс полномочий, который Spring Security учитывает при проверке роли. */
    private static final String ROLE_PREFIX = "ROLE_";

    private final Long userId;

    /** Передаёт Spring Security роль из учётной записи пользователя. */
    StudyNotesUserDetails(Long userId, String login, String passwordHash, UserRole role) {
        super(login, passwordHash, AuthorityUtils.createAuthorityList(ROLE_PREFIX + role.name()));
        this.userId = userId;
    }
}
